package com.cat.wom.seed;

import com.cat.wom.config.SeedProperties;
import com.cat.wom.iam.domain.UserAccount;
import com.cat.wom.iam.domain.UserAccountRepository;
import com.cat.wom.shared.auth.Role;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Development seed.
 * <p>
 * If POC_SAMPLE_CSV points at the CSV produced by scripts/derive-sample-data.py, identities and
 * names observed in NORMALISED_EVENT are imported. That source has no credit-limit, credit-type or
 * effective-date columns, so those fields are left NULL rather than invented.
 * <p>
 * Without a sample CSV, a bounded synthetic dataset is inserted and every row is labelled
 * data_origin=SYNTHETIC. It is not presented as the user's sample.
 */
@Component
public class PocDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PocDataSeeder.class);
    private static final String SEED_ACTOR = "seed";

    private final SeedProperties properties;
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public PocDataSeeder(SeedProperties properties, UserAccountRepository users, PasswordEncoder passwordEncoder,
            JdbcTemplate jdbc, Clock clock) {
        this.properties = properties;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            log.info("POC seeding disabled");
            return;
        }
        seedUser("operator", "POC Operator", Role.OPERATOR, properties.operatorPassword());
        seedUser("viewer", "POC Viewer", Role.VIEWER, properties.viewerPassword());

        Long existing = jdbc.queryForObject("select count(*) from credit_record", Long.class);
        if (existing != null && existing > 0) {
            log.info("credit_record already has {} rows; seed skipped", existing);
            return;
        }

        if (properties.sampleCsv() != null && !properties.sampleCsv().isBlank()) {
            Path csv = Path.of(properties.sampleCsv());
            if (Files.isRegularFile(csv)) {
                importObservedSample(csv);
                return;
            }
            log.warn("POC_SAMPLE_CSV is set but the file does not exist: {}", csv.toAbsolutePath());
        }

        seedSynthetic(properties.syntheticFallbackRecords());
    }

    private void seedUser(String username, String displayName, Role role, String rawPassword) {
        if (users.findByUsername(username).isPresent()) {
            return;
        }
        users.save(new UserAccount(0, username, displayName, role, passwordEncoder.encode(rawPassword), true));
        log.info("Seeded POC user '{}' with role {}", username, role);
    }

    private void importObservedSample(Path csv) {
        try {
            List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
            if (lines.isEmpty() || !lines.getFirst().toLowerCase().contains("primary_identity")) {
                log.error("Sample CSV is missing the primary_identity header; falling back to synthetic data");
                seedSynthetic(properties.syntheticFallbackRecords());
                return;
            }

            LocalDateTime now = LocalDateTime.now(clock);
            List<Object[]> rows = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (int i = 1; i < lines.size() && rows.size() < properties.maxSampleRecords(); i++) {
                List<String> columns = parseCsvLine(lines.get(i));
                if (columns.isEmpty()) {
                    continue;
                }
                String identity = columns.getFirst();
                String name = columns.size() > 1 ? columns.get(1) : null;
                if (identity == null || identity.isBlank() || !seen.add(identity)) {
                    continue;
                }
                if (identity.length() > 50) {
                    identity = identity.substring(0, 50);
                }
                if (name != null && name.length() > 255) {
                    name = name.substring(0, 255);
                }
                rows.add(new Object[]{identity, name, "OBSERVED_SAMPLE", SEED_ACTOR, Timestamp.valueOf(now)});
            }
            insertRows(rows);
            log.info("Imported {} identities observed in the provided sample (credit fields left NULL)",
                    rows.size());
        } catch (IOException ex) {
            log.error("Failed to read sample CSV; falling back to synthetic data", ex);
            seedSynthetic(properties.syntheticFallbackRecords());
        }
    }

    private void seedSynthetic(int count) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Object[]> rows = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            rows.add(new Object[]{String.format("66%09d", 9_000_000 + i), "Synthetic Customer " + i,
                    "SYNTHETIC", SEED_ACTOR, Timestamp.valueOf(now.minusMinutes(i))});
        }
        insertRows(rows);
        log.info("Seeded {} SYNTHETIC credit records; these are not the user's sample data", rows.size());
    }

    private void insertRows(List<Object[]> rows) {
        if (rows.isEmpty()) {
            return;
        }
        jdbc.batchUpdate("""
                insert into credit_record (primary_identity, customer_name, status, data_origin, version,
                    created_by, created_at)
                values (?, ?, 'ACTIVE', ?, 0, ?, ?)
                """, rows);
    }

    /** Minimal CSV reader for the two-column derived file; supports quoted fields. */
    static List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        values.add(current.toString());
        return values;
    }

    @SuppressWarnings("unused")
    private static BigDecimal decimal(String value) {
        return value == null || value.isBlank() ? null : new BigDecimal(value);
    }
}
