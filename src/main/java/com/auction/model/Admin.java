package com.auction.model;

import com.auction.model.enums.UserRole;
import java.time.LocalDateTime;

public class Admin extends User {
    private int permissionsLevel;

    public Admin(long id, String username, String email, String passwordHash,
                 LocalDateTime createdAt, Address address, int permissionsLevel) {
        super(id, username, email, passwordHash, createdAt, address);
        this.permissionsLevel = permissionsLevel;
    }

    public Admin() {}

    @Override
    public UserRole getRole() { return UserRole.ADMIN; }

    public int getPermissionsLevel() { return permissionsLevel; }
    public void setPermissionsLevel(int permissionsLevel) { this.permissionsLevel = permissionsLevel; }

    @Override
    public String prettyPrint() {
        return String.format("[Admin #%d] %s | Email: %s | Nivel permisiuni: %d",
                id, username, email, permissionsLevel);
    }
}
