package com.stationhub.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScenarioTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @TempDir
    Path tempDir;

    @Test
    void basicScenarioMatchesTheExpectedOutputTree() throws Exception {
        Path input = Path.of("docs", "samples", "basic.input.json");
        Path expected = Path.of("docs", "samples", "basic.expected.json");
        Path output = tempDir.resolve("basic.actual.json");

        new Engine().run(input, output);

        JsonNode expectedTree = MAPPER.readTree(expected.toFile());
        JsonNode actualTree = MAPPER.readTree(output.toFile());

        assertEquals(expectedTree, actualTree);
    }
}
