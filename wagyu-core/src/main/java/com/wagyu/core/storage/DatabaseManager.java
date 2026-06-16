package com.wagyu.core.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseManager.class);
    private static final String DB_URL = "jdbc:sqlite:wagyu.db";
    private static Connection connection;

    private DatabaseManager() {
    }

    public static synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(DB_URL);
            initializeSchema();
            logger.info("Database connection established");
        }
        return connection;
    }

    private static void initializeSchema() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS proxy_transactions (
                    id TEXT PRIMARY KEY,
                    request_method TEXT,
                    request_uri TEXT,
                    request_headers TEXT,
                    request_body BLOB,
                    response_status INTEGER,
                    response_headers TEXT,
                    response_body BLOB,
                    response_time_ms INTEGER,
                    intercepted BOOLEAN DEFAULT FALSE,
                    modified BOOLEAN DEFAULT FALSE,
                    timestamp DATETIME DEFAULT CURRENT_TIMESTAMP
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS projects (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    description TEXT,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS repeater_requests (
                    id TEXT PRIMARY KEY,
                    project_id TEXT,
                    name TEXT,
                    request_method TEXT,
                    request_uri TEXT,
                    request_headers TEXT,
                    request_body BLOB,
                    response_status INTEGER,
                    response_headers TEXT,
                    response_body BLOB,
                    response_time_ms INTEGER,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (project_id) REFERENCES projects(id)
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS intruder_attacks (
                    id TEXT PRIMARY KEY,
                    project_id TEXT,
                    attack_type TEXT,
                    target_host TEXT,
                    target_port INTEGER,
                    base_request TEXT,
                    payload_positions TEXT,
                    payload_sets TEXT,
                    status TEXT DEFAULT 'PENDING',
                    started_at DATETIME,
                    completed_at DATETIME,
                    total_requests INTEGER DEFAULT 0,
                    completed_requests INTEGER DEFAULT 0,
                    FOREIGN KEY (project_id) REFERENCES projects(id)
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS intruder_results (
                    id TEXT PRIMARY KEY,
                    attack_id TEXT,
                    payload_position INTEGER,
                    payload_value TEXT,
                    request_data BLOB,
                    response_status INTEGER,
                    response_length INTEGER,
                    response_time_ms INTEGER,
                    response_hash TEXT,
                    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (attack_id) REFERENCES intruder_attacks(id)
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS collaborator_interactions (
                    id TEXT PRIMARY KEY,
                    subdomain TEXT,
                    interaction_type TEXT,
                    source_ip TEXT,
                    data BLOB,
                    received_at DATETIME DEFAULT CURRENT_TIMESTAMP
                )
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS scanner_findings (
                    id TEXT PRIMARY KEY,
                    project_id TEXT,
                    target_url TEXT,
                    vulnerability_type TEXT,
                    severity TEXT,
                    confidence TEXT,
                    evidence TEXT,
                    remediation TEXT,
                    found_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (project_id) REFERENCES projects(id)
                )
            """);

            logger.info("Database schema initialized successfully");
        }
    }

    public static void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.info("Database connection closed");
            }
        } catch (SQLException e) {
            logger.error("Error closing database connection", e);
        }
    }
}
