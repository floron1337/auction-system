package com.auction.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

// Singleton cu double-checked locking
public final class DatabaseConfig {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseConfig.class);
    private static final String DB_URL = "jdbc:sqlite:auction.db";

    private static volatile DatabaseConfig instance;
    private Connection connection;

    private DatabaseConfig() {
        try {
            connection = DriverManager.getConnection(DB_URL);
            connection.createStatement().execute("PRAGMA foreign_keys = ON");
            logger.info("Conexiune SQLite stabilita: {}", DB_URL);
            initSchema();
        } catch (SQLException e) {
            logger.error("Eroare la conexiunea cu baza de date", e);
            throw new RuntimeException("Nu se poate conecta la baza de date", e);
        }
    }

    public static DatabaseConfig getInstance() {
        if (instance == null) {
            synchronized (DatabaseConfig.class) {
                if (instance == null) {
                    instance = new DatabaseConfig();
                }
            }
        }
        return instance;
    }

    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection(DB_URL);
                connection.createStatement().execute("PRAGMA foreign_keys = ON");
                logger.warn("Reconectare la baza de date.");
            }
        } catch (SQLException e) {
            logger.error("Eroare la reconectare DB", e);
            throw new RuntimeException("Eroare reconectare DB", e);
        }
        return connection;
    }

    private void initSchema() throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT UNIQUE NOT NULL,
                    email TEXT UNIQUE NOT NULL,
                    password_hash TEXT NOT NULL,
                    role TEXT NOT NULL CHECK(role IN ('BIDDER','SELLER','ADMIN')),
                    balance REAL DEFAULT 0,
                    rating REAL DEFAULT 0,
                    permissions_level INTEGER DEFAULT 0,
                    street TEXT, city TEXT, country TEXT, postal_code TEXT,
                    created_at TEXT NOT NULL
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS categories (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT UNIQUE NOT NULL,
                    description TEXT
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS products (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    seller_id INTEGER NOT NULL,
                    category_id INTEGER,
                    title TEXT NOT NULL,
                    description TEXT,
                    condition TEXT NOT NULL,
                    FOREIGN KEY (seller_id) REFERENCES users(id),
                    FOREIGN KEY (category_id) REFERENCES categories(id)
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS auctions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    product_id INTEGER NOT NULL,
                    type TEXT NOT NULL CHECK(type IN ('STANDARD','DUTCH','SEALED')),
                    starting_price REAL NOT NULL,
                    current_price REAL,
                    reserve_price REAL,
                    floor_price REAL,
                    price_drop_per_hour REAL,
                    start_time TEXT NOT NULL,
                    end_time TEXT NOT NULL,
                    status TEXT NOT NULL,
                    winner_id INTEGER,
                    FOREIGN KEY (product_id) REFERENCES products(id),
                    FOREIGN KEY (winner_id) REFERENCES users(id)
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS bids (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    auction_id INTEGER NOT NULL,
                    bidder_id INTEGER NOT NULL,
                    amount REAL NOT NULL,
                    placed_at TEXT NOT NULL,
                    status TEXT NOT NULL,
                    FOREIGN KEY (auction_id) REFERENCES auctions(id),
                    FOREIGN KEY (bidder_id) REFERENCES users(id)
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS payments (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    auction_id INTEGER NOT NULL,
                    bidder_id INTEGER NOT NULL,
                    amount REAL NOT NULL,
                    method TEXT NOT NULL,
                    status TEXT NOT NULL,
                    paid_at TEXT NOT NULL,
                    FOREIGN KEY (auction_id) REFERENCES auctions(id),
                    FOREIGN KEY (bidder_id) REFERENCES users(id)
                )
            """);
            st.execute("""
                CREATE TABLE IF NOT EXISTS reviews (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    auction_id INTEGER NOT NULL,
                    reviewer_id INTEGER NOT NULL,
                    reviewee_id INTEGER NOT NULL,
                    rating INTEGER NOT NULL CHECK(rating BETWEEN 1 AND 5),
                    comment TEXT,
                    created_at TEXT NOT NULL,
                    FOREIGN KEY (auction_id) REFERENCES auctions(id),
                    FOREIGN KEY (reviewer_id) REFERENCES users(id),
                    FOREIGN KEY (reviewee_id) REFERENCES users(id)
                )
            """);
            logger.info("Schema bazei de date initializata cu succes.");
        }
    }

    public void seedDemoData() {
        try (var st = connection.createStatement();
             var rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
            if (rs.getInt(1) > 0) return;
        } catch (SQLException e) {
            logger.warn("Nu s-a putut verifica seed data: {}", e.getMessage());
            return;
        }
        try (var st = connection.createStatement()) {
            // parola hash pentru "parola123" - SHA-256 simplu
            String hash = hashPassword("parola123");
            st.execute("INSERT INTO users(username,email,password_hash,role,balance,created_at) VALUES('admin1','admin@auction.ro','" + hash + "','ADMIN',0,datetime('now'))");
            st.execute("INSERT INTO users(username,email,password_hash,role,balance,created_at) VALUES('seller1','seller1@auction.ro','" + hash + "','SELLER',0,datetime('now'))");
            st.execute("INSERT INTO users(username,email,password_hash,role,balance,created_at) VALUES('bidder1','bidder1@auction.ro','" + hash + "','BIDDER',5000,datetime('now'))");
            st.execute("INSERT INTO categories(name,description) VALUES('Electronice','Telefoane, laptopuri, gadgeturi')");
            st.execute("INSERT INTO categories(name,description) VALUES('Auto','Masini, motociclete, piese')");
            st.execute("INSERT INTO categories(name,description) VALUES('Arta','Picturi, sculpturi, antichitati')");
            st.execute("INSERT INTO products(seller_id,category_id,title,description,condition) VALUES(2,1,'iPhone 14 Pro','Stare excelenta, garantie 6 luni','LIKE_NEW')");
            st.execute("INSERT INTO products(seller_id,category_id,title,description,condition) VALUES(2,2,'BMW E46','Motor 2.0 diesel, 2003','USED')");
            st.execute("INSERT INTO auctions(product_id,type,starting_price,reserve_price,start_time,end_time,status) VALUES(1,'STANDARD',2000,2500,datetime('now','-1 hour'),datetime('now','+23 hours'),'ACTIVE')");
            st.execute("INSERT INTO auctions(product_id,type,starting_price,floor_price,price_drop_per_hour,start_time,end_time,status) VALUES(2,'DUTCH',15000,8000,500,datetime('now','-2 hours'),datetime('now','+22 hours'),'ACTIVE')");
            logger.info("Date demo inserate cu succes.");
        } catch (SQLException e) {
            logger.error("Eroare la inserarea datelor demo", e);
        }
    }

    public static String hashPassword(String password) {
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            var sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 nu este disponibil", e);
        }
    }
}
