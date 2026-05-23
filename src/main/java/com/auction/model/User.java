package com.auction.model;

import com.auction.interfaces.Auditable;
import com.auction.interfaces.Identifiable;
import com.auction.interfaces.Printable;
import com.auction.model.enums.UserRole;
import java.time.LocalDateTime;
import java.util.Objects;

public abstract class User implements Identifiable<Long>, Printable, Auditable {
    protected long id;
    protected String username;
    protected String email;
    protected String passwordHash;
    protected LocalDateTime createdAt;
    protected Address address;

    protected User(long id, String username, String email, String passwordHash,
                   LocalDateTime createdAt, Address address) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
        this.address = address;
    }

    protected User() {}

    public abstract UserRole getRole();

    @Override
    public Long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Address getAddress() { return address; }
    public void setAddress(Address address) { this.address = address; }

    @Override
    public String getAuditDescription() {
        return String.format("User[%s, role=%s]", username, getRole());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User u)) return false;
        return id == u.id && Objects.equals(username, u.username);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, username);
    }
}
