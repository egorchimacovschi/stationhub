package com.stationhub.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.stationhub.app.EngineContext;
import com.stationhub.domain.ClientTier;
import com.stationhub.domain.DataType;
import com.stationhub.domain.Reading;
import com.stationhub.domain.TemperatureForecastReading;
import com.stationhub.domain.TemperatureReading;
import com.stationhub.io.JsonIO;
import com.stationhub.response.QueryDenied;
import com.stationhub.response.QueryOk;
import com.stationhub.storage.InMemoryReadingStore;
import com.stationhub.time.Interval;
import com.stationhub.time.SimulationClock;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CommandBehaviorTest {

    private static final LocalDate DAY = LocalDate.of(2026, 3, 10);
    private static final LocalDateTime TIMESTAMP = LocalDateTime.of(2026, 3, 10, 2, 12);
    private static final Interval SLOT_ONE = new Interval(1);

    private static EngineContext context() {
        return new EngineContext(new SimulationClock(), new InMemoryReadingStore());
    }

    private static TemperatureReading temperature(double celsius) {
        return new TemperatureReading(DAY, SLOT_ONE, celsius);
    }

    @Test
    void publishIsIgnoredWhileTheFeedIsOff() {
        EngineContext context = context();

        new PublishCommand(TIMESTAMP, new WriteCommand.ReadingsPayload(List.of(temperature(4.2))))
                .execute(context);

        assertTrue(context.store().find(DataType.TEMPERATURE, DAY, SLOT_ONE).isEmpty());
        assertTrue(context.output().isEmpty());
    }

    @Test
    void correctWorksWhileTheFeedIsOff() {
        EngineContext context = context();
        TemperatureReading reading = temperature(4.2);

        new CorrectCommand(TIMESTAMP, new WriteCommand.ReadingsPayload(List.of(reading)))
                .execute(context);

        assertSame(reading, context.store().find(DataType.TEMPERATURE, DAY, SLOT_ONE).orElseThrow());
        assertTrue(context.output().isEmpty());
    }

    @Test
    void commandsWithTheSameTimestampRunInFileOrder(@TempDir Path dir) throws IOException {
        Path input = dir.resolve("order.input.json");
        Files.writeString(input, """
                [
                  {"command":"publish","timestamp":"2026-03-10T00:30","payload":{"readings":[
                    {"stream":"TEMPERATURE","date":"2026-03-10","interval":"00:00 - 00:30","celsius":1.0}]}},
                  {"command":"startFeed","timestamp":"2026-03-10T00:30"},
                  {"command":"publish","timestamp":"2026-03-10T00:30","payload":{"readings":[
                    {"stream":"TEMPERATURE","date":"2026-03-10","interval":"00:00 - 00:30","celsius":2.0}]}}
                ]
                """);

        EngineContext context = context();
        for (Command command : JsonIO.readCommands(input)) {
            command.execute(context);
        }

        Reading stored = context.store().find(DataType.TEMPERATURE, DAY, SLOT_ONE).orElseThrow();
        assertEquals(Double.valueOf(2.0), stored.values().get("celsius"));
        assertTrue(context.output().isEmpty());
    }

    @Test
    void basicIsDeniedForecastWhileProIsAllowed() {
        TemperatureForecastReading forecast =
                new TemperatureForecastReading(DAY, new Interval(4), 5.5, 0.8);

        EngineContext basic = context();
        basic.store().save(forecast);
        new QueryCommand(TIMESTAMP, new QueryCommand.QueryPayload(ClientTier.BASIC,
                DataType.TEMPERATURE_FORECAST, "LATEST", null, null)).execute(basic);

        QueryDenied denied = (QueryDenied) basic.output().get(0);
        assertEquals("Access denied: TEMPERATURE_FORECAST requires a PRO plan.", denied.getReason());

        EngineContext pro = context();
        pro.store().save(forecast);
        new QueryCommand(TIMESTAMP, new QueryCommand.QueryPayload(ClientTier.PRO,
                DataType.TEMPERATURE_FORECAST, "LATEST", null, null)).execute(pro);

        assertInstanceOf(QueryOk.class, pro.output().get(0));
    }
}
