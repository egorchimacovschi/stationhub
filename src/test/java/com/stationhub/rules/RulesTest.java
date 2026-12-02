package com.stationhub.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RulesTest {

    @Test
    void outsideRangeMessageHasASpaceBeforeTheViolation() {
        String message = Rules.field("Celsius", 75.0, Rules.between(-60, 60)).orElseThrow();

        assertEquals("Celsius 75.0 is outside the allowed range [-60, 60]; reading skipped.", message);
    }

    @Test
    void belowMinimumMessageMatchesTheDocumentedPattern() {
        String message = Rules.field("Pm25", -3.0, Rules.atLeast(0)).orElseThrow();

        assertEquals("Pm25 -3.0 is below the minimum 0; reading skipped.", message);
    }

    @Test
    void positiveMessageMatchesTheDocumentedPattern() {
        String message = Rules.field("AlertLevel", 0.0, Rules.positive()).orElseThrow();

        assertEquals("AlertLevel 0.0 must be positive; reading skipped.", message);
    }

    @Test
    void missingValueMessageMatchesTheDocumentedPattern() {
        String message = Rules.field("Celsius", null, Rules.between(-60, 60)).orElseThrow();

        assertEquals("Celsius is missing; reading skipped.", message);
        assertTrue(Rules.field("Celsius", 10.0, Rules.between(-60, 60)).isEmpty());
    }
}
