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
 * Ensures existing PostgreSQL table check constraints allow all active enum values,
 * and that all new columns / tables added by feature upgrades exist in the database.
 * Since hibernate.ddl-auto=update does not alter existing CHECK constraints or add
 * columns to tables with existing rows, this runner applies those changes safely on startup.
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

            log.info("Running database schema migrations...");

            // ── Booking status check constraint ──────────────────────────────
            stmt.execute("ALTER TABLE app.bookings DROP CONSTRAINT IF EXISTS bookings_status_check");
            stmt.execute("ALTER TABLE app.bookings ADD CONSTRAINT bookings_status_check " +
                    "CHECK (status IN ('PENDING_PAYMENT', 'PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'ACTIVE', 'COMPLETED'))");

            // ── Payment status check constraint ──────────────────────────────
            stmt.execute("ALTER TABLE app.payments DROP CONSTRAINT IF EXISTS payments_status_check");
            stmt.execute("ALTER TABLE app.payments ADD CONSTRAINT payments_status_check " +
                    "CHECK (status IN ('PENDING', 'PAID', 'SUCCESS', 'FAILED', 'REFUNDED'))");

            // ── Equipment location columns (Phase 1) ─────────────────────────
            stmt.execute("ALTER TABLE app.equipment ADD COLUMN IF NOT EXISTS latitude DOUBLE PRECISION");
            stmt.execute("ALTER TABLE app.equipment ADD COLUMN IF NOT EXISTS longitude DOUBLE PRECISION");
            stmt.execute("ALTER TABLE app.equipment ADD COLUMN IF NOT EXISTS pickup_address VARCHAR(500)");

            // Index for location-based queries (bounding box pre-filter)
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_equipment_lat_lng ON app.equipment (latitude, longitude) " +
                    "WHERE latitude IS NOT NULL AND longitude IS NOT NULL");

            // ── Equipment images table (Phase 2) ────────────────────────────
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS app.equipment_images (
                    id BIGSERIAL PRIMARY KEY,
                    equipment_id BIGINT NOT NULL REFERENCES app.equipment(id) ON DELETE CASCADE,
                    storage_path VARCHAR(500) NOT NULL,
                    sort_order INT NOT NULL DEFAULT 0,
                    uploaded_at TIMESTAMP NOT NULL DEFAULT NOW()
                )
                """);
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_equipment_images_equipment_id ON app.equipment_images (equipment_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_equipment_images_sort_order ON app.equipment_images (equipment_id, sort_order)");

            // ── Operational events table (Phase 4) ──────────────────────────
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS app.operational_events (
                    id BIGSERIAL PRIMARY KEY,
                    timestamp TIMESTAMP NOT NULL DEFAULT NOW(),
                    severity VARCHAR(10) NOT NULL,
                    component VARCHAR(100),
                    operation VARCHAR(100),
                    message VARCHAR(2000),
                    correlation_id VARCHAR(100),
                    related_entity_id BIGINT,
                    exception_summary VARCHAR(500)
                )
                """);
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_op_events_timestamp ON app.operational_events (timestamp DESC)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_op_events_severity ON app.operational_events (severity)");

            // ── DLT records table (Phase 4) ──────────────────────────────────
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS app.dlt_records (
                    id BIGSERIAL PRIMARY KEY,
                    topic VARCHAR(200) NOT NULL,
                    payload_summary VARCHAR(500),
                    exception_summary VARCHAR(500),
                    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                    replay_attempts INT NOT NULL DEFAULT 0,
                    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
                    replayed_at TIMESTAMP,
                    admin_note VARCHAR(500)
                )
                """);
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_dlt_records_status ON app.dlt_records (status)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_dlt_records_created_at ON app.dlt_records (created_at DESC)");

            // ── Users: add enabled column if missing (for account deactivation) ──
            stmt.execute("ALTER TABLE app.app_users ADD COLUMN IF NOT EXISTS enabled BOOLEAN NOT NULL DEFAULT TRUE");

            // ── User sessions table (JWT refresh/session tracking) ──────────
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS app.user_sessions (
                    id VARCHAR(36) PRIMARY KEY,
                    user_id BIGINT NOT NULL REFERENCES app.app_users(id) ON DELETE CASCADE,
                    refresh_token_hash VARCHAR(128) NOT NULL,
                    ip_address VARCHAR(64),
                    user_agent VARCHAR(500),
                    revoked BOOLEAN NOT NULL DEFAULT FALSE,
                    expires_at TIMESTAMP NOT NULL,
                    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
                    last_accessed_at TIMESTAMP NOT NULL DEFAULT NOW()
                )
                """);
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_user_sessions_user_id ON app.user_sessions (user_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_user_sessions_refresh_hash ON app.user_sessions (refresh_token_hash)");

            log.info("Database schema migrations completed successfully.");

        } catch (Exception e) {
            log.warn("Database schema migration encountered an error: {}", e.getMessage());
        }
    }
}
