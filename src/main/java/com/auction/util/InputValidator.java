package com.auction.util;

import com.auction.exception.ValidationException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

public final class InputValidator {
    public static final int MIN_PASSWORD_LENGTH = 6;
    public static final int MIN_USERNAME_LENGTH = 3;

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern USERNAME_PATTERN =
            Pattern.compile("^[A-Za-z0-9_]{3,}$");

    private InputValidator() {}

    public static void validateEmail(String email) throws ValidationException {
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new ValidationException("Adresa de email invalida: " + email);
        }
    }

    public static void validateUsername(String username) throws ValidationException {
        if (username == null || !USERNAME_PATTERN.matcher(username).matches()
                || username.length() < MIN_USERNAME_LENGTH) {
            throw new ValidationException(
                    "Username invalid. Minim " + MIN_USERNAME_LENGTH + " caractere alfanumerice.");
        }
    }

    public static void validatePassword(String password) throws ValidationException {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException(
                    "Parola prea scurta. Minim " + MIN_PASSWORD_LENGTH + " caractere.");
        }
    }

    public static void validatePositiveAmount(BigDecimal amount) throws ValidationException {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Suma trebuie sa fie strict pozitiva.");
        }
    }

    public static void validateDateRange(LocalDateTime start, LocalDateTime end) throws ValidationException {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new ValidationException("Data de sfarsit trebuie sa fie dupa data de inceput.");
        }
    }

    public static void validateRating(int rating) throws ValidationException {
        if (rating < 1 || rating > 5) {
            throw new ValidationException("Rating-ul trebuie sa fie intre 1 si 5.");
        }
    }

    public static BigDecimal parseBigDecimal(String input) throws ValidationException {
        try {
            var value = new BigDecimal(input.trim());
            validatePositiveAmount(value);
            return value;
        } catch (NumberFormatException e) {
            throw new ValidationException("Suma invalida: " + input);
        }
    }

    public static long parseLong(String input) throws ValidationException {
        try {
            return Long.parseLong(input.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Numar invalid: " + input);
        }
    }

    public static int parseInt(String input) throws ValidationException {
        try {
            return Integer.parseInt(input.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Numar intreg invalid: " + input);
        }
    }
}
