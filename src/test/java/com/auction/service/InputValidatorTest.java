package com.auction.service;

import com.auction.exception.ValidationException;
import com.auction.util.InputValidator;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class InputValidatorTest {

    @Test
    void validEmail() {
        assertDoesNotThrow(() -> InputValidator.validateEmail("user@example.com"));
    }

    @Test
    void invalidEmailNoAt() {
        assertThrows(ValidationException.class, () -> InputValidator.validateEmail("notanemail"));
    }

    @Test
    void invalidEmailNoDomain() {
        assertThrows(ValidationException.class, () -> InputValidator.validateEmail("user@"));
    }

    @Test
    void nullEmail() {
        assertThrows(ValidationException.class, () -> InputValidator.validateEmail(null));
    }

    @Test
    void validPositiveAmount() {
        assertDoesNotThrow(() -> InputValidator.validatePositiveAmount(BigDecimal.valueOf(100)));
    }

    @Test
    void zeroAmountRejected() {
        assertThrows(ValidationException.class, () ->
                InputValidator.validatePositiveAmount(BigDecimal.ZERO));
    }

    @Test
    void negativeAmountRejected() {
        assertThrows(ValidationException.class, () ->
                InputValidator.validatePositiveAmount(BigDecimal.valueOf(-10)));
    }

    @Test
    void validUsername() {
        assertDoesNotThrow(() -> InputValidator.validateUsername("john123"));
    }

    @Test
    void usernameTooShort() {
        assertThrows(ValidationException.class, () -> InputValidator.validateUsername("ab"));
    }

    @Test
    void passwordTooShort() {
        assertThrows(ValidationException.class, () -> InputValidator.validatePassword("abc"));
    }

    @Test
    void validPassword() {
        assertDoesNotThrow(() -> InputValidator.validatePassword("parola123"));
    }

    @Test
    void ratingOutOfRange() {
        assertThrows(ValidationException.class, () -> InputValidator.validateRating(6));
        assertThrows(ValidationException.class, () -> InputValidator.validateRating(0));
    }

    @Test
    void validRating() {
        assertDoesNotThrow(() -> InputValidator.validateRating(3));
    }
}
