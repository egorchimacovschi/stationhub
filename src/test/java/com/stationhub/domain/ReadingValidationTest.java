package com.stationhub.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.stationhub.time.Interval;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ReadingValidationTest {

    private static final LocalDate DAY = LocalDate.of(2026, 3, 10);
    private static final Interval SLOT = new Interval(1);

    private static Optional<String> validate(TemperatureReading reading) {
        return reading.validate(Optional.empty());
    }

    @Test
    void temperatureChecksItsRangeAndRequiredField() {
        assertTrue(validate(new TemperatureReading(DAY, SLOT, -60.0)).isEmpty());
        assertTrue(validate(new TemperatureReading(DAY, SLOT, 60.0)).isEmpty());

        assertEquals("Celsius -60.1 is outside the allowed range [-60, 60]; reading skipped.",
                validate(new TemperatureReading(DAY, SLOT, -60.1)).orElseThrow());
        assertEquals("Celsius 60.1 is outside the allowed range [-60, 60]; reading skipped.",
                validate(new TemperatureReading(DAY, SLOT, 60.1)).orElseThrow());
        assertEquals("Celsius is missing; reading skipped.",
                validate(new TemperatureReading(DAY, SLOT, null)).orElseThrow());
    }

    @Test
    void temperatureForecastChecksBothFieldsAndReportsTheFirstFailure() {
        assertTrue(new TemperatureForecastReading(DAY, SLOT, -60.0, 0.0)
                .validate(Optional.empty()).isEmpty());
        assertTrue(new TemperatureForecastReading(DAY, SLOT, 60.0, 1.0)
                .validate(Optional.empty()).isEmpty());

        assertEquals("Celsius 60.1 is outside the allowed range [-60, 60]; reading skipped.",
                new TemperatureForecastReading(DAY, SLOT, 60.1, 0.5)
                        .validate(Optional.empty()).orElseThrow());
        assertEquals("Confidence -0.1 is outside the allowed range [0, 1]; reading skipped.",
                new TemperatureForecastReading(DAY, SLOT, 10.0, -0.1)
                        .validate(Optional.empty()).orElseThrow());
        assertEquals("Confidence 1.1 is outside the allowed range [0, 1]; reading skipped.",
                new TemperatureForecastReading(DAY, SLOT, 10.0, 1.1)
                        .validate(Optional.empty()).orElseThrow());

        assertEquals("Celsius is missing; reading skipped.",
                new TemperatureForecastReading(DAY, SLOT, null, 0.5)
                        .validate(Optional.empty()).orElseThrow());
        assertEquals("Confidence is missing; reading skipped.",
                new TemperatureForecastReading(DAY, SLOT, 10.0, null)
                        .validate(Optional.empty()).orElseThrow());

        assertEquals("Celsius 61.0 is outside the allowed range [-60, 60]; reading skipped.",
                new TemperatureForecastReading(DAY, SLOT, 61.0, 2.0)
                        .validate(Optional.empty()).orElseThrow());
    }

    @Test
    void airQualityChecksMinimumMissingFieldAndJump() {
        assertTrue(new AirQualityReading(DAY, SLOT, 0.0).validate(Optional.empty()).isEmpty());

        assertEquals("Pm25 -0.1 is below the minimum 0; reading skipped.",
                new AirQualityReading(DAY, SLOT, -0.1).validate(Optional.empty()).orElseThrow());
        assertEquals("Pm25 is missing; reading skipped.",
                new AirQualityReading(DAY, SLOT, null).validate(Optional.empty()).orElseThrow());

        AirQualityReading previous = new AirQualityReading(DAY, SLOT, 10.0);

        assertTrue(new AirQualityReading(DAY, new Interval(2), 260.0)
                .validate(Optional.of(previous)).isEmpty());
        assertEquals("Pm25 jumped by more than 250 compared with the previous reading; reading skipped.",
                new AirQualityReading(DAY, new Interval(2), 260.1)
                        .validate(Optional.of(previous)).orElseThrow());
    }

    @Test
    void airQualityComparesWithARecordFromThePreviousDay() {
        AirQualityReading yesterday = new AirQualityReading(DAY.minusDays(1), new Interval(40), 10.0);

        assertTrue(new AirQualityReading(DAY, SLOT, 260.0)
                .validate(Optional.of(yesterday)).isEmpty());
        assertEquals("Pm25 jumped by more than 250 compared with the previous reading; reading skipped.",
                new AirQualityReading(DAY, SLOT, 260.1)
                        .validate(Optional.of(yesterday)).orElseThrow());
    }

    @Test
    void airQualityForecastChecksBothFieldsAndReportsTheFirstFailure() {
        assertTrue(new AirQualityForecastReading(DAY, SLOT, 0.0, 0.1)
                .validate(Optional.empty()).isEmpty());

        assertEquals("Pm25 -0.1 is below the minimum 0; reading skipped.",
                new AirQualityForecastReading(DAY, SLOT, -0.1, 1.0)
                        .validate(Optional.empty()).orElseThrow());
        assertEquals("AlertLevel 0.0 must be positive; reading skipped.",
                new AirQualityForecastReading(DAY, SLOT, 1.0, 0.0)
                        .validate(Optional.empty()).orElseThrow());
        assertEquals("AlertLevel -1.0 must be positive; reading skipped.",
                new AirQualityForecastReading(DAY, SLOT, 1.0, -1.0)
                        .validate(Optional.empty()).orElseThrow());

        assertEquals("Pm25 is missing; reading skipped.",
                new AirQualityForecastReading(DAY, SLOT, null, 1.0)
                        .validate(Optional.empty()).orElseThrow());
        assertEquals("AlertLevel is missing; reading skipped.",
                new AirQualityForecastReading(DAY, SLOT, 1.0, null)
                        .validate(Optional.empty()).orElseThrow());

        assertEquals("Pm25 -1.0 is below the minimum 0; reading skipped.",
                new AirQualityForecastReading(DAY, SLOT, -1.0, 0.0)
                        .validate(Optional.empty()).orElseThrow());
    }

    @Test
    void windChecksBothFieldsAndReportsTheFirstFailure() {
        assertTrue(new WindReading(DAY, SLOT, 0.0, 0.0).validate(Optional.empty()).isEmpty());
        assertTrue(new WindReading(DAY, SLOT, 400.0, 400.0).validate(Optional.empty()).isEmpty());

        assertEquals("SpeedKmh -0.1 is outside the allowed range [0, 400]; reading skipped.",
                new WindReading(DAY, SLOT, -0.1, 100.0)
                        .validate(Optional.empty()).orElseThrow());
        assertEquals("SpeedKmh 400.1 is outside the allowed range [0, 400]; reading skipped.",
                new WindReading(DAY, SLOT, 400.1, 100.0)
                        .validate(Optional.empty()).orElseThrow());
        assertEquals("GustKmh -0.1 is outside the allowed range [0, 400]; reading skipped.",
                new WindReading(DAY, SLOT, 100.0, -0.1)
                        .validate(Optional.empty()).orElseThrow());
        assertEquals("GustKmh 400.1 is outside the allowed range [0, 400]; reading skipped.",
                new WindReading(DAY, SLOT, 100.0, 400.1)
                        .validate(Optional.empty()).orElseThrow());

        assertEquals("SpeedKmh is missing; reading skipped.",
                new WindReading(DAY, SLOT, null, 100.0)
                        .validate(Optional.empty()).orElseThrow());
        assertEquals("GustKmh is missing; reading skipped.",
                new WindReading(DAY, SLOT, 100.0, null)
                        .validate(Optional.empty()).orElseThrow());

        assertEquals("SpeedKmh 500.0 is outside the allowed range [0, 400]; reading skipped.",
                new WindReading(DAY, SLOT, 500.0, 500.0)
                        .validate(Optional.empty()).orElseThrow());
    }

    @Test
    void precipitationChecksBothFieldsAndReportsTheFirstFailure() {
        assertTrue(new PrecipitationReading(DAY, SLOT, 0.0, 0.0)
                .validate(Optional.empty()).isEmpty());
        assertTrue(new PrecipitationReading(DAY, SLOT, 1000.0, 1000.0)
                .validate(Optional.empty()).isEmpty());

        assertEquals("RainMm -0.1 is below the minimum 0; reading skipped.",
                new PrecipitationReading(DAY, SLOT, -0.1, 10.0)
                        .validate(Optional.empty()).orElseThrow());
        assertEquals("SnowMm -0.1 is below the minimum 0; reading skipped.",
                new PrecipitationReading(DAY, SLOT, 10.0, -0.1)
                        .validate(Optional.empty()).orElseThrow());

        assertEquals("RainMm is missing; reading skipped.",
                new PrecipitationReading(DAY, SLOT, null, 10.0)
                        .validate(Optional.empty()).orElseThrow());
        assertEquals("SnowMm is missing; reading skipped.",
                new PrecipitationReading(DAY, SLOT, 10.0, null)
                        .validate(Optional.empty()).orElseThrow());

        assertEquals("RainMm -1.0 is below the minimum 0; reading skipped.",
                new PrecipitationReading(DAY, SLOT, -1.0, -1.0)
                        .validate(Optional.empty()).orElseThrow());
    }
}
