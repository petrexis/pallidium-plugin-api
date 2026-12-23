package cz.petrexis.pallidium.plugin;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContractTypesTest {

    @Test
    void rangesOverlapWhenTheyShareALevel() {
        ApiLevelRange host = new ApiLevelRange(2, 3);

        assertTrue(new ApiLevelRange(1, 2).overlaps(host));
        assertTrue(new ApiLevelRange(3, 5).overlaps(host));
        assertFalse(ApiLevelRange.only(1).overlaps(host));
        assertFalse(ApiLevelRange.only(4).overlaps(host));
        assertThrows(IllegalArgumentException.class, () -> new ApiLevelRange(2, 1));
    }

    @Test
    void pathsStayInTheJobFolder() {
        for (String bad : new String[]{"", "/a", "../a", "a/../b", "a//b", "a/", "C:/a", "a\\b"}) {
            assertThrows(IllegalArgumentException.class, () -> new FileEntry("1", bad, OptionalLong.empty(), FileEntry.Availability.UNKNOWN), bad);
        }
        new FileEntry("1", "Show/..hidden name.mkv", OptionalLong.of(1), FileEntry.Availability.ONLINE);
    }

    @Test
    void textsOfValuesShowNoSecretAndNoLink() {
        String shown = new Settings(Map.of("password", "s3cret")).toString()
                + new Input.Links(List.of(URI.create("http://host.example/s3cret")))
                + new Input.Magnet("magnet:?xt=urn:btih:s3cret")
                + new StartRequest(Set.of("1"), Optional.of("s3cret"));

        assertFalse(shown.contains("s3cret"), shown);
    }

    @Test
    void settingsAreTyped() {
        Settings settings = new Settings(Map.of("port", " 8080 ", "tls", "true", "empty", ""));

        assertEquals(8080, settings.number("port", 1));
        assertTrue(settings.flag("tls", false));
        assertTrue(settings.text("empty").isEmpty());
    }

    @Test
    void fieldsThatMakeNoSenseAreRefused() {
        Label label = new Label("a", "b");

        assertThrows(IllegalArgumentException.class, () -> SettingField.choice("mode", label, List.of()));
        assertThrows(IllegalArgumentException.class, () -> SettingField.secret("key", label).withDefault("x"));
        assertThrows(IllegalArgumentException.class, () -> SettingField.text("Bad key", label));
        assertTrue(SettingField.address("url", label).asRequired().address());
    }
}
