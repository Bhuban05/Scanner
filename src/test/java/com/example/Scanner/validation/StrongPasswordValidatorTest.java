package com.example.Scanner.validation;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class StrongPasswordValidatorTest {

    private final StrongPasswordValidator validator = new StrongPasswordValidator();

    @ParameterizedTest
    @ValueSource(strings = {"Passw0rdA", "Abcdefg1", "VeryLongPassword123"})
    void acceptsStrongPasswords(String password) {
        assertThat(validator.isValid(password, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Short1A", "alllowercase1", "ALLUPPERCASE1", "NoDigitsHere", ""})
    void rejectsWeakPasswords(String password) {
        assertThat(validator.isValid(password, null)).isFalse();
    }

    @org.junit.jupiter.api.Test
    void rejectsPasswordsLongerThanBcryptLimit() {
        assertThat(validator.isValid("Aa1" + "x".repeat(70), null)).isFalse();
    }
}
