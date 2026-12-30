package com.proyojon.app;

import java.nio.file.*;
import java.sql.*;

public class Database {
    private static final String URL = "jdbc:sqlite:data/proyojon.db";
    static {
        try {
            Files.createDirectories(Path.of("data"));
            try (Connection c = getConnection(); Statement s = c.createStatement()) {
                s.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS requests (
                      id INTEGER PRIMARY KEY AUTOINCREMENT,
                      module TEXT NOT NULL,
                      title TEXT NOT NULL,
                      details TEXT NOT NULL,
                      contact TEXT NOT NULL,
                      status TEXT NOT NULL DEFAULT 'Open',
                      created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
                s.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS users (
                      id INTEGER PRIMARY KEY AUTOINCREMENT,
                      name TEXT NOT NULL,
                      email TEXT NOT NULL UNIQUE,
                      password TEXT NOT NULL,
                      role TEXT NOT NULL DEFAULT 'USER',
                      created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            }
        } catch (Exception e) { throw new RuntimeException("Database initialization failed", e); }
    }
    public static Connection getConnection() throws SQLException { return DriverManager.getConnection(URL); }
}
