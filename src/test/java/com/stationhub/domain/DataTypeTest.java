package com.stationhub.domain;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.stationhub.exception.AccessDeniedException;
import org.junit.jupiter.api.Test;

class DataTypeTest {

    @Test
    void basicClientIsDeniedForecastWithTheExactMessage() {
        AccessDeniedException error = assertThrows(AccessDeniedException.class,
                () -> DataType.TEMPERATURE_FORECAST.requireReadableBy(ClientTier.BASIC));

        assertEquals("Access denied: TEMPERATURE_FORECAST requires a PRO plan.", error.getMessage());
    }

    @Test
    void proClientMayReadForecast() {
        assertDoesNotThrow(() -> DataType.TEMPERATURE_FORECAST.requireReadableBy(ClientTier.PRO));
    }
}
