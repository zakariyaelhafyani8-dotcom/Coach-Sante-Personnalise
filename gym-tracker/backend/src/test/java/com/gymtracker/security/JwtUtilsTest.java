package com.gymtracker.security;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilsTest {

    @Test
    void validSecretAndExpirationAreAccepted() {
        JwtUtils utils = new JwtUtils();
        ReflectionTestUtils.setField(utils, "jwtSecret", "VALID_SECRET_012345678901234567890123456789");
        ReflectionTestUtils.setField(utils, "jwtExpirationMs", 604800000L);

        assertDoesNotThrow(utils::validateConfiguration);
    }

    @Test
    void shortSecretIsRejected() {
        JwtUtils utils = new JwtUtils();
        ReflectionTestUtils.setField(utils, "jwtSecret", "short");
        ReflectionTestUtils.setField(utils, "jwtExpirationMs", 604800000L);

        assertThrows(IllegalStateException.class, utils::validateConfiguration);
    }

    @Test
    void blankSecretIsRejected() {
        JwtUtils utils = new JwtUtils();
        ReflectionTestUtils.setField(utils, "jwtSecret", "   ");
        ReflectionTestUtils.setField(utils, "jwtExpirationMs", 604800000L);

        assertThrows(IllegalStateException.class, utils::validateConfiguration);
    }
}
