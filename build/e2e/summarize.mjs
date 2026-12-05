import fs from "node:fs";

const file = process.argv[2] ?? "build/e2e/results.json";
const report = JSON.parse(fs.readFileSync(file, "utf8"));
const specs = [];
function walk(suite, path) {
  const name = path ? `${path} > ${suite.title}` : suite.title;
  for (const s of suite.suites ?? []) walk(s, name);
  for (const spec of suite.specs ?? []) {
    for (const test of spec.tests ?? []) {
      for (const result of test.results ?? []) {
        specs.push({
          line: spec.line,
          title: `${name} > ${spec.title}`,
          status: result.status,
          error: (result.errors ?? []).map((e) => e.message ?? e.value ?? "").join("\n").slice(0, 2500),
        });
      }
    }
  }
}
for (const suite of report.suites ?? []) walk(suite, "");

const failed = specs.filter((s) => s.status !== "passed" && s.status !== "skipped");
console.log(`total=${specs.length} failed=${failed.length}`);
for (const f of failed) {
  console.log(`\n### ${f.title} (line ${f.line})`);
  console.log(f.error.split("\n").slice(0, 16).join("\n"));
}
