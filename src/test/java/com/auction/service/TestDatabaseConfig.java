package com.auction.service;

import java.sql.Connection;

// Utilitar pentru injectarea conexiunii in-memory in teste
public final class TestDatabaseConfig {
    private static Connection sharedConnection;

    private TestDatabaseConfig() {}

    public static void setConnection(Connection conn) {
        sharedConnection = conn;
    }

    public static Connection getConnection() {
        return sharedConnection;
    }
}
