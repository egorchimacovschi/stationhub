package com.stationhub.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.stationhub.app.EngineContext;
import com.stationhub.domain.ClientTier;
import com.stationhub.domain.DataType;
import com.stationhub.exception.InvalidInputException;
import com.stationhub.storage.InMemoryReadingStore;
import com.stationhub.time.SimulationClock;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class QueryCommandTest {

    private static final LocalDateTime TIMESTAMP = LocalDateTime.of(2026, 3, 10, 0, 33);

    private final EngineContext context =
            new EngineContext(new SimulationClock(), new InMemoryReadingStore());

    private QueryCommand query(String target, LocalDateTime from, LocalDateTime to) {
        return new QueryCommand(TIMESTAMP,
                new QueryCommand.QueryPayload(ClientTier.BASIC, DataType.TEMPERATURE, target, from, to));
    }

    @Test
    void queryWithoutTargetOrWindowIsRejected() {
        InvalidInputException error = assertThrows(InvalidInputException.class,
                () -> query(null, null, null).execute(context));

        assertEquals("query needs target or both from and to", error.getMessage());
    }

    @Test
    void queryWithOnlyFromIsRejected() {
        InvalidInputException error = assertThrows(InvalidInputException.class,
                () -> query(null, TIMESTAMP, null).execute(context));

        assertEquals("query needs target or both from and to", error.getMessage());
    }

    @Test
    void queryWithFromAfterToIsRejected() {
        InvalidInputException error = assertThrows(InvalidInputException.class,
                () -> query(null, TIMESTAMP, TIMESTAMP.minusMinutes(30)).execute(context));

        assertEquals("query from must not be after to", error.getMessage());
    }

    @Test
    void queryWithInvalidTargetIsRejected() {
        InvalidInputException error = assertThrows(InvalidInputException.class,
                () -> query("not-a-date", null, null).execute(context));

        assertEquals("Invalid query target: not-a-date", error.getMessage());
    }
}
