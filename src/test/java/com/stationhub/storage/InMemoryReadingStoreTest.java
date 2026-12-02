package com.stationhub.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.stationhub.domain.DataType;
import com.stationhub.domain.Reading;
import com.stationhub.domain.TemperatureReading;
import com.stationhub.time.Interval;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class InMemoryReadingStoreTest {

    private static final LocalDate DAY = LocalDate.of(2026, 3, 10);

    private final InMemoryReadingStore store = new InMemoryReadingStore();

    private static TemperatureReading temperature(LocalDate date, int slot, double celsius) {
        return new TemperatureReading(date, new Interval(slot), celsius);
    }

    @Test
    void saveThenFind() {
        TemperatureReading reading = temperature(DAY, 1, 4.2);
        store.save(reading);

        assertSame(reading, store.find(DataType.TEMPERATURE, DAY, new Interval(1)).orElseThrow());
        assertTrue(store.find(DataType.TEMPERATURE, DAY, new Interval(2)).isEmpty());
        assertTrue(store.find(DataType.WIND, DAY, new Interval(1)).isEmpty());
    }

    @Test
    void saveReplacesTheReadingInTheSameSlot() {
        store.save(temperature(DAY, 1, 4.2));
        TemperatureReading replacement = temperature(DAY, 1, 9.9);
        store.save(replacement);

        assertSame(replacement, store.find(DataType.TEMPERATURE, DAY, new Interval(1)).orElseThrow());
        assertEquals(1, store.range(DataType.TEMPERATURE, DAY.atStartOfDay(), DAY.atTime(1, 0)).size());
    }

    @Test
    void rangeKeepsOnlySlotsFullyInsideTheWindow() {
        TemperatureReading slot2 = temperature(DAY, 2, 1.0);
        store.save(slot2);

        assertEquals(List.of(slot2),
                store.range(DataType.TEMPERATURE, DAY.atTime(0, 30), DAY.atTime(1, 0)));
        assertTrue(store.range(DataType.TEMPERATURE, DAY.atTime(0, 45), DAY.atTime(1, 30)).isEmpty());
        assertTrue(store.range(DataType.TEMPERATURE, DAY.atTime(0, 0), DAY.atTime(0, 59)).isEmpty());
    }

    @Test
    void rangeWorksAcrossMidnight() {
        TemperatureReading late = temperature(DAY, 48, 1.0);
        TemperatureReading early = temperature(DAY.plusDays(1), 1, 2.0);
        store.save(late);
        store.save(early);

        List<Reading> found = store.range(DataType.TEMPERATURE,
                DAY.atTime(23, 30), DAY.plusDays(1).atTime(0, 30));

        assertEquals(List.of(late, early), found);
    }

    @Test
    void rangeIsEmptyWhenNothingIsStored() {
        assertTrue(store.range(DataType.TEMPERATURE, DAY.atStartOfDay(), DAY.atTime(23, 59)).isEmpty());
    }

    @Test
    void latestReturnsTheNewestStoredReading() {
        TemperatureReading slot5 = temperature(DAY, 5, 5.0);
        store.save(slot5);
        store.save(temperature(DAY, 3, 3.0));

        assertSame(slot5, store.latest(DataType.TEMPERATURE).orElseThrow());

        TemperatureReading nextDay = temperature(DAY.plusDays(1), 1, 7.0);
        store.save(nextDay);

        assertSame(nextDay, store.latest(DataType.TEMPERATURE).orElseThrow());
        assertTrue(store.latest(DataType.WIND).isEmpty());
    }

    @Test
    void previousValidFindsAnEarlierSlotOnTheSameDay() {
        TemperatureReading slot1 = temperature(DAY, 1, 1.0);
        store.save(slot1);
        TemperatureReading slot5 = temperature(DAY, 5, 5.0);
        store.save(slot5);

        assertSame(slot1, store.previousValid(slot5).orElseThrow());
        assertTrue(store.previousValid(temperature(DAY, 1, 9.0)).isEmpty());
    }

    @Test
    void previousValidFallsBackToAnEarlierDay() {
        TemperatureReading yesterday = temperature(DAY.minusDays(1), 10, 10.0);
        store.save(yesterday);

        assertSame(yesterday,
                store.previousValid(temperature(DAY, 1, 20.0)).orElseThrow());
        assertSame(yesterday,
                store.previousValid(temperature(DAY.plusDays(1), 1, 20.0)).orElseThrow());
    }
}
