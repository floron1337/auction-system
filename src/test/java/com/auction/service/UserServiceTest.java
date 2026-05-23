package com.auction.service;

import com.auction.exception.ValidationException;
import com.auction.model.Bidder;
import com.auction.model.User;
import com.auction.model.enums.UserRole;
import com.auction.repository.UserRepository;
import org.junit.jupiter.api.*;
import java.sql.*;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserServiceTest {
    private static UserService userService;
    private static Connection conn;

    @BeforeAll
    static void setup() throws Exception {
        conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        conn.createStatement().execute("""
            CREATE TABLE users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT UNIQUE NOT NULL,
                email TEXT UNIQUE NOT NULL,
                password_hash TEXT NOT NULL,
                role TEXT NOT NULL,
                balance REAL DEFAULT 0,
                rating REAL DEFAULT 0,
                permissions_level INTEGER DEFAULT 0,
                street TEXT, city TEXT, country TEXT, postal_code TEXT,
                created_at TEXT NOT NULL
            )
        """);
        // injecteaza conexiunea in-memory
        TestDatabaseConfig.setConnection(conn);
        userService = new UserService(new TestUserRepository(conn));
    }

    @AfterAll
    static void teardown() throws Exception {
        if (conn != null && !conn.isClosed()) conn.close();
    }

    @Test
    @Order(1)
    void registerValidBidder() throws Exception {
        User user = userService.register("testuser", "test@test.com", "parola123", UserRole.BIDDER);
        assertNotNull(user);
        assertEquals("testuser", user.getUsername());
        assertInstanceOf(Bidder.class, user);
    }

    @Test
    @Order(2)
    void registerDuplicateUsername() throws Exception {
        userService.register("dupeuser", "dupe@test.com", "parola123", UserRole.BIDDER);
        assertThrows(ValidationException.class, () ->
                userService.register("dupeuser", "other@test.com", "parola123", UserRole.BIDDER));
    }

    @Test
    @Order(3)
    void registerDuplicateEmail() throws Exception {
        userService.register("user2", "unique@email.com", "parola123", UserRole.BIDDER);
        assertThrows(ValidationException.class, () ->
                userService.register("user3", "unique@email.com", "parola123", UserRole.BIDDER));
    }

    @Test
    @Order(4)
    void registerInvalidEmail() {
        assertThrows(ValidationException.class, () ->
                userService.register("user4", "not-an-email", "parola123", UserRole.BIDDER));
    }

    @Test
    @Order(5)
    void registerPasswordTooShort() {
        assertThrows(ValidationException.class, () ->
                userService.register("user5", "user5@test.com", "abc", UserRole.BIDDER));
    }

    @Test
    @Order(6)
    void loginSuccess() throws Exception {
        userService.register("logintest", "login@test.com", "parola123", UserRole.BIDDER);
        User user = userService.login("logintest", "parola123");
        assertNotNull(user);
        assertEquals("logintest", user.getUsername());
    }

    @Test
    @Order(7)
    void loginWrongPassword() throws Exception {
        assertThrows(ValidationException.class, () ->
                userService.login("logintest", "wrongpassword"));
    }

    @Test
    @Order(8)
    void loginNonExistentUser() {
        assertThrows(ValidationException.class, () ->
                userService.login("ghost", "parola123"));
    }
}
