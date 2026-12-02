package com.stationhub.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.stationhub.exception.InvalidInputException;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class IntervalTest {

    @Test
    void containingMapsTheDayBoundariesToSlotsOneAndFortyEight() {
        assertEquals(1, Interval.containing(LocalTime.of(0, 0)).slot());
        assertEquals(1, Interval.containing(LocalTime.of(0, 29)).slot());
        assertEquals(2, Interval.containing(LocalTime.of(0, 30)).slot());
        assertEquals(48, Interval.containing(LocalTime.of(23, 30)).slot());
        assertEquals(48, Interval.containing(LocalTime.of(23, 59)).slot());
    }

    @Test
    void parseAcceptsTheFirstAndTheLastSlot() {
        assertEquals(1, Interval.parse("00:00 - 00:30").slot());
        assertEquals(48, Interval.parse("23:30 - 00:00").slot());
    }

    @Test
    void everySlotRoundTripsThroughToStringAndParse() {
        for (int slot = 1; slot <= Interval.SLOTS_PER_DAY; slot++) {
            Interval interval = new Interval(slot);

            assertEquals(interval, Interval.parse(interval.toString()), "slot " + slot);
            assertEquals(slot, Interval.containing(interval.start()).slot(), "start of slot " + slot);
            assertEquals(slot, Interval.containing(interval.end().minusMinutes(1)).slot(),
                    "last minute of slot " + slot);
        }
    }

    @Test
    void parseRejectsBadFormatAndWrongEndTime() {
        assertThrows(InvalidInputException.class, () -> Interval.parse("00:00-00:30"));
        assertThrows(InvalidInputException.class, () -> Interval.parse("00:00 - 00:31"));
    }
}
