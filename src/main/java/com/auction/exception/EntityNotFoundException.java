package com.auction.exception;

public class EntityNotFoundException extends RuntimeException {
    public EntityNotFoundException(String message) {
        super(message);
    }

    public EntityNotFoundException(String entityType, long id) {
        super(entityType + " cu id=" + id + " nu a fost gasit.");
    }
}
