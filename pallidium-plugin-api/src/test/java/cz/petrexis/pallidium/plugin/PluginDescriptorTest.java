package cz.petrexis.pallidium.plugin;

import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.io.InputStream;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginDescriptorTest {

    static final String GOOD = """
            {"id": "example", "version": "1.2.3", "apiLevel": {"min": 1, "max": 1}, "mainClass": "a.b.Main", "publisher": "Someone",
             "name": {"en": "Example", "cs": "P\\u0159\\u00edklad"}, "description": {"en": "An example.", "cs": "Ukázka."},
             "accepts": ["MAGNET", "TORRENT"], "capabilities": ["SELECT_FILES"]}
            """;

    static Stream<String> bad() {
        return Stream.of(GOOD.replace("\"example\"", "\"../x\""), GOOD.replace("1.2.3", "1.2"), GOOD.replace("\"min\": 1", "\"min\": 0"),
                GOOD.replace("a.b.Main", "a/b"), GOOD.replace("\"Someone\"", "\" \""), GOOD.replace("\"en\": \"Example\",", ""),
                GOOD.replace("[\"MAGNET\", \"TORRENT\"]", "[]"), GOOD.replace("\"publisher\"", "\"publishr\""));
    }

    private static boolean schemaAccepts(String json) throws IOException {
        try (InputStream in = PluginDescriptor.class.getResourceAsStream(PluginDescriptor.SCHEMA_RESOURCE)) {
            JsonSchema schema = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012).getSchema(in);
            return schema.validate(new com.fasterxml.jackson.databind.ObjectMapper().readTree(json)).isEmpty();
        }
    }

    @Test
    void readsEveryMember() throws IOException {
        PluginDescriptor descriptor = PluginDescriptor.parseStrictly(GOOD);

        assertEquals("example", descriptor.id());
        assertEquals("Příklad", descriptor.name().cs());
        assertEquals(new ApiLevelRange(1, 1), descriptor.apiLevel());
        assertEquals(Set.of(InputType.MAGNET, InputType.TORRENT), descriptor.accepts());
        assertEquals(EnumSet.of(Capability.SELECT_FILES), descriptor.capabilities());
        assertTrue(schemaAccepts(GOOD));
    }

    @ParameterizedTest
    @MethodSource("bad")
    void refusesInTheParserAndInTheSchema(String json) throws IOException {
        assertThrows(IllegalArgumentException.class, () -> PluginDescriptor.parseStrictly(json));
        assertTrue(!schemaAccepts(json), json);
    }

    @Test
    void aHostIgnoresWhatALaterLevelAdds() {
        String later = GOOD.replace("\"SELECT_FILES\"", "\"SELECT_FILES\", \"FLY\"").replace("{\"id\"", "{\"extra\": [1.5, null, true], \"id\"");

        assertEquals(EnumSet.of(Capability.SELECT_FILES), PluginDescriptor.parse(later).capabilities());
        assertThrows(IllegalArgumentException.class, () -> PluginDescriptor.parseStrictly(later));
    }

    @Test
    void refusesBrokenJson() {
        for (String broken : new String[]{"", "{", GOOD + "x", "{\"id\":\"a\",\"id\":\"b\"}", "[".repeat(50), "{\"a\":01}", "{\"a\":\"\\u12\"}"}) {
            assertThrows(IllegalArgumentException.class, () -> PluginDescriptor.parse(broken), broken);
        }
    }
}
