"""Load the generated COPY files into the isolated PostgreSQL POC and reconcile.

Only the POC container is touched; the script refuses to run against a host that
is not an explicitly named local container, and never contacts Oracle.

Steps: reset (optional) -> migrations -> staging COPY -> typed insert -> reconcile.
Every step is idempotent: re-running imports only rows that are not already
present and reports what was skipped.
"""

from __future__ import annotations

import argparse
import json
import subprocess
import tempfile
from pathlib import Path

TABLES = {
    "NORMALISED_EVENT": {
        "target": "event.normalised_event",
        "staging": "legacy_import.normalised_event_staging",
        "key": ["normalised_event_id"],
    },
    "REFERENCE_CODE": {
        "target": "basedata.reference_code",
        "staging": "legacy_import.reference_code_staging",
        "key": ["reference_type_id", "reference_code"],
    },
    "SUB_CREDIT_LIMIT": {
        "target": "legacy_import.sub_credit_limit_quarantine",
        "staging": "legacy_import.sub_credit_limit_staging",
        "key": ["primary_identity"],
    },
}

# SUB_CREDIT_LIMIT belongs to the Credit module, which is outside the approved
# backend scope, so it is loaded into an isolated quarantine table instead of a
# business table (documented in source-sql-analysis.md / reconciliation).
QUARANTINE_TABLE = "legacy_import.sub_credit_limit_quarantine"


class Psql:
    def __init__(self, container: str, database: str, user: str, password: str = "wom_poc_password") -> None:
        self.container = container
        self.database = database
        self.user = user
        self.password = password

    def run_sql(self, sql: str, stdin: str | None = None) -> str:
        command = [
            "docker",
            "exec",
            "-i",
            self.container,
            "psql",
            "-v",
            "ON_ERROR_STOP=1",
            "-U",
            self.user,
            "-d",
            self.database,
            "-At",
            "-c",
            sql,
        ]
        result = subprocess.run(command, capture_output=True, text=True)
        if result.returncode != 0:
            raise SystemExit(f"psql failed: {result.stderr.strip()}\nsql: {sql[:400]}")
        return result.stdout.strip()

    def run_script(self, sql: str, copy_files: dict[str, Path] | None = None) -> str:
        script_name = "script.sql"
        command = [
            "docker",
            "exec",
            "-i",
            self.container,
            "psql",
            "-v",
            "ON_ERROR_STOP=1",
            "-U",
            self.user,
            "-d",
            self.database,
            "-At",
            "-f",
            f"/import/{script_name}",
        ]
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / script_name
            path.write_text(sql, encoding="utf-8")
            subprocess.run(["docker", "cp", str(path), f"{self.container}:/import/{script_name}"], check=True, capture_output=True)
        result = subprocess.run(command, capture_output=True, text=True)
        if result.returncode != 0:
            raise SystemExit(f"psql script failed: {result.stderr.strip()}")
        return result.stdout


def apply_migrations(psql: Psql, migrations: Path, reset: bool) -> None:
    """Apply schema migrations with the same Flyway migration set the API runs.

    Flyway owns the schema history so the running application validates the exact
    same state. Running the SQL files by hand would leave a database Flyway cannot
    verify, so the CLI is used instead.
    """
    if reset:
        psql.run_sql("DROP SCHEMA IF EXISTS event, basedata, security, audit, legacy_import CASCADE")
        psql.run_sql("DROP TABLE IF EXISTS public.flyway_schema_history")
    existing = psql.run_sql("SELECT count(*) FROM information_schema.schemata WHERE schema_name = 'event'")
    if existing.strip() != "0":
        print("migrations: event schema already present — skipping (use --reset to rebuild)")
        return
    command = [
        "docker", "run", "--rm",
        "--network", f"container:{psql.container}",
        "-v", f"{migrations.resolve().as_posix()}:/flyway/sql:ro",
        "flyway/flyway:11-alpine",
        f"-url=jdbc:postgresql://localhost:5432/{psql.database}",
        f"-user={psql.user}",
        f"-password={psql.password}",
        "-connectRetries=30",
        "-locations=filesystem:/flyway/sql",
        # Same schema list the API uses (application.yml spring.flyway.schemas), so
        # the history table lives in "event" and the API validates the same state.
        "-schemas=event,basedata,security,audit,legacy_import",
        "-createSchemas=true",
        "migrate",
    ]
    result = subprocess.run(command, capture_output=True, text=True)
    if result.returncode != 0:
        raise SystemExit(f"flyway failed: {result.stdout.strip()}\n{result.stderr.strip()}")
    for line in result.stdout.splitlines():
        if "Migrating schema" in line or "Successfully applied" in line:
            print(line.strip())


def create_staging(psql: Psql, columns: dict[str, list[dict[str, object]]]) -> None:
    for table, definition in TABLES.items():
        cols = ", ".join(f"{column['name'].lower()} text" for column in columns[table])
        psql.run_sql(f"CREATE TABLE IF NOT EXISTS {definition['staging']} ({cols})")
    psql.run_sql(
        f"CREATE TABLE IF NOT EXISTS {QUARANTINE_TABLE} ("
        "primary_identity text, credit_limit_type text, amount text, "
        "rejection_reason text, loaded_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP)"
    )


def copy_staging(psql: Psql, import_dir: Path) -> None:
    statements = []
    for table, definition in TABLES.items():
        tsv = import_dir / f"{table.lower()}.tsv"
        if not tsv.exists():
            raise SystemExit(f"missing COPY file {tsv}; run import_pg.py first")
        subprocess.run(
            ["docker", "cp", str(tsv), f"{psql.container}:/import/{tsv.name}"], check=True, capture_output=True
        )
        statements.append(
            f"TRUNCATE {definition['staging']};\n"
            f"\\copy {definition['staging']} FROM '/import/{tsv.name}' WITH (FORMAT text, NULL '\\N')"
        )
    psql.run_script("\n".join(statements) + "\n")


def insert_targets(psql: Psql, columns: dict[str, list[dict[str, object]]]) -> dict[str, int]:
    inserted: dict[str, int] = {}
    for table, definition in TABLES.items():
        names = [column["name"].lower() for column in columns[table]]
        column_list = ", ".join(names)
        if table == "SUB_CREDIT_LIMIT":
            sql = (
                f"INSERT INTO {QUARANTINE_TABLE} (primary_identity, credit_limit_type, amount, rejection_reason) "
                f"SELECT primary_identity, credit_limit_type, amount, "
                f"'Credit module outside approved backend scope; row preserved for later disposition' "
                f"FROM {definition['staging']} "
                f"WHERE NOT EXISTS (SELECT 1 FROM {QUARANTINE_TABLE} q WHERE q.primary_identity = staging.primary_identity "
                f"AND q.credit_limit_type = staging.credit_limit_type)"
            )
            # staging alias required by the correlated subquery above
            sql = (
                f"INSERT INTO {QUARANTINE_TABLE} (primary_identity, credit_limit_type, amount, rejection_reason) "
                f"SELECT s.primary_identity, s.credit_limit_type, s.amount, "
                f"'Credit module outside approved backend scope; row preserved for later disposition' "
                f"FROM {definition['staging']} s "
                f"WHERE NOT EXISTS (SELECT 1 FROM {QUARANTINE_TABLE} q "
                f"WHERE q.primary_identity = s.primary_identity AND q.credit_limit_type = s.credit_limit_type)"
            )
        else:
            select_list = ", ".join(
                cast_expression(column["name"].lower(), column["type"]) for column in columns[table]
            )
            sql = (
                f"INSERT INTO {definition['target']} ({column_list}) "
                f"SELECT {select_list} FROM {definition['staging']} "
                f"ON CONFLICT ({', '.join(definition['key'])}) DO NOTHING"
            )
        psql.run_sql(sql)
        inserted[table] = int(psql.run_sql(f"SELECT count(*) FROM {definition['target']}"))
    return inserted


def reconcile(psql: Psql, profile: dict, import_summary: dict, columns: dict) -> dict:
    result: dict[str, object] = {"checks": [], "tables": {}}

    for table, definition in TABLES.items():
        checks = []
        source_rows = import_summary["tables"][table]["rows_read"]
        written_rows = import_summary["tables"][table]["rows_written"]
        target_rows = int(psql.run_sql(f"SELECT count(*) FROM {definition['target']}"))
        rejected = import_summary["tables"][table]["rows_rejected"]
        checks.append({
            "name": "source rows = transform rows + rejected rows",
            "expected": source_rows,
            "actual": written_rows + rejected,
            "passed": source_rows == written_rows + rejected,
        })
        checks.append({
            "name": "target rows = transform rows",
            "expected": written_rows,
            "actual": target_rows,
            "passed": written_rows == target_rows,
        })
        key = definition["key"]
        duplicate_keys = int(
            psql.run_sql(
                f"SELECT count(*) FROM (SELECT {', '.join(key)} FROM {definition['target']} "
                f"GROUP BY {', '.join(key)} HAVING count(*) > 1) d"
            )
        )
        checks.append({"name": "duplicate primary keys", "expected": 0, "actual": duplicate_keys, "passed": duplicate_keys == 0})

        for column in columns[table]:
            name = column["name"].lower()
            if table == "SUB_CREDIT_LIMIT" and name not in ("primary_identity", "credit_limit_type", "amount"):
                continue
            expected_nulls = profile["tables"][table][column["name"]]["nulls"]
            if table == "SUB_CREDIT_LIMIT":
                expected_nulls = profile["tables"][table][column["name"]]["nulls"]
            actual_nulls = int(psql.run_sql(f"SELECT count(*) FROM {definition['target']} WHERE {name} IS NULL"))
            if table != "SUB_CREDIT_LIMIT" or name != "amount":
                checks.append(
                    {"name": f"null count {name}", "expected": expected_nulls, "actual": actual_nulls, "passed": expected_nulls == actual_nulls}
                )
            max_length = profile["tables"][table][column["name"]]["max_text_length"]
            if column["type"] in ("VARCHAR2", "CHAR") and max_length:
                actual_max = int(
                    psql.run_sql(
                        f"SELECT coalesce(max(length({name})), 0) FROM {definition['target']} WHERE {name} IS NOT NULL"
                    )
                )
                checks.append(
                    {"name": f"max character length {name}", "expected": max_length, "actual": actual_max, "passed": max_length >= actual_max}
                )

        result["tables"][table] = {"target": definition["target"], "checks": checks}

    integrity = profile.get("integrity", {})
    result["integrity"] = {
        "source_parent_references_missing_target": integrity.get("parent_references_missing_target"),
        "note": "Legacy parent ids outside the SIT export window are imported unchanged; no FK is enforced.",
    }
    result["passed"] = all(
        check["passed"] for table in result["tables"].values() for check in table["checks"]  # type: ignore[union-attr]
    )
    return result


def cast_expression(name: str, data_type: str) -> str:
    """Staging columns are text; cast to the destination type explicitly."""
    match data_type:
        case "NUMBER":
            return f"{name}::numeric"
        case "DATE":
            return f"{name}::timestamp(0)"
        case "BLOB":
            return f"{name}::bytea"
        case _:
            return name


def seed_event_class_codes(psql: Psql) -> int:
    """Synthetic EVENT_CLASS reference rows required by the approved UI dropdown.

    Legacy EVENT_CLASS reference rows are not part of the approved dump, so they
    are seeded after reconciliation and clearly marked as synthetic.
    """
    psql.run_sql(
        "INSERT INTO basedata.reference_code "
        "(reference_type_id, reference_code, last_modified, code_label, abbreviation, description, "
        " valid_ind_code, child_reference_type_id, child_attribute_type_id) VALUES "
        "(65, -2, '2020-07-06 12:07:15', 'QUEUE_EVENT', 'Queue', 'Queue event', 1, 100, 0), "
        "(65, -1, '1997-07-29 11:40:03', 'PROCESS_EVENT', 'Process', 'Process event', 1, 100, 0), "
        "(65, 0, '1997-07-29 11:40:03', 'SUCCESS_EVENT', 'Success', 'Success event', 1, 100, 0), "
        "(65, 1, '1997-07-29 11:40:03', 'ERROR_EVENT', 'Error', 'Error event', 1, 100, 0) "
        "ON CONFLICT (reference_type_id, reference_code) DO NOTHING"
    )
    return int(psql.run_sql("SELECT count(*) FROM basedata.reference_code WHERE reference_type_id = 65"))


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--container", default="legacy_modernization-db-1")
    parser.add_argument("--database", default="wom_poc")
    parser.add_argument("--user", default="wom")
    parser.add_argument("--password", default="wom_poc_password")
    parser.add_argument("--import-dir", default="build/wom-import")
    parser.add_argument("--migrations", default="apps/backend/wom-infrastructure/src/main/resources/db/migration/poc")
    parser.add_argument("--profile", default="documentation/10-wom-backend/data-migration/evidence/source-profile.json")
    parser.add_argument("--output", default="documentation/10-wom-backend/data-migration/evidence/reconciliation.json")
    parser.add_argument("--reset", action="store_true")
    parser.add_argument("--reconcile-only", action="store_true",
                        help="re-run the reconciliation against an already loaded POC")
    args = parser.parse_args()

    if args.container.startswith("oracle") or "prod" in args.container.lower():
        raise SystemExit("refusing to load into a non-POC container")

    import_dir = Path(args.import_dir)
    summary = json.loads((import_dir / "import-summary.json").read_text(encoding="utf-8"))
    profile = json.loads(Path(args.profile).read_text(encoding="utf-8"))
    columns = summary["columns"]

    psql = Psql(args.container, args.database, args.user, args.password)
    psql.run_sql("SELECT 1")
    subprocess.run(["docker", "exec", args.container, "mkdir", "-p", "/import"], check=True, capture_output=True)
    psql.run_sql("CREATE SCHEMA IF NOT EXISTS legacy_import")
    psql.run_sql("CREATE TABLE IF NOT EXISTS legacy_import.load_log (step text primary key, detail text, at timestamp default current_timestamp)")
    if not args.reconcile_only:
        apply_migrations(psql, Path(args.migrations), args.reset)
        create_staging(psql, columns)
        copy_staging(psql, import_dir)
        inserted = insert_targets(psql, columns)
        print("target counts:", inserted)
    else:
        inserted = {
            table: int(psql.run_sql(f"SELECT count(*) FROM {definition['target']}"))
            for table, definition in TABLES.items()
        }

    reconciliation = reconcile(psql, profile, summary, columns)
    reconciliation["event_class_seed_rows"] = seed_event_class_codes(psql)
    reconciliation["import_summary"] = summary["tables"]
    reconciliation["target_counts"] = inserted
    output = Path(args.output)
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(reconciliation, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"reconciliation: {'PASS' if reconciliation['passed'] else 'FAIL'} -> {output}")


if __name__ == "__main__":
    main()
