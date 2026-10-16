package com.farm.equipmentRental.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

/**
 * Ensures existing PostgreSQL table check constraints allow all active enum values.
 * Since hibernate.ddl-auto=update does not alter existing CHECK constraints, this runner
 * updates constraints such as bookings_status_check on application startup.
 */
@Component
public class DatabaseSchemaMigrationRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSchemaMigrationRunner.class);
    private final DataSource dataSource;

    public DatabaseSchemaMigrationRunner(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            log.info("Synchronizing PostgreSQL check constraints with current entity enums...");
            
            stmt.execute("ALTER TABLE app.bookings DROP CONSTRAINT IF EXISTS bookings_status_check");
            stmt.execute("ALTER TABLE app.bookings ADD CONSTRAINT bookings_status_check " +
                    "CHECK (status IN ('PENDING_PAYMENT', 'PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'ACTIVE', 'COMPLETED'))");

            stmt.execute("ALTER TABLE app.payments DROP CONSTRAINT IF EXISTS payments_status_check");
            stmt.execute("ALTER TABLE app.payments ADD CONSTRAINT payments_status_check " +
                    "CHECK (status IN ('PENDING', 'PAID', 'SUCCESS', 'FAILED', 'REFUNDED'))");

            log.info("PostgreSQL check constraints successfully synchronized.");
        } catch (Exception e) {
            log.warn("Could not synchronize PostgreSQL check constraints: {}", e.getMessage());
        }
    }
}
