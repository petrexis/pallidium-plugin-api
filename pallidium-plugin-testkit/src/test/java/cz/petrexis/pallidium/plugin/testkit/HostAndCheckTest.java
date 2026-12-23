package cz.petrexis.pallidium.plugin.testkit;

import cz.petrexis.pallidium.plugin.PluginDescriptor;
import cz.petrexis.pallidium.plugin.Settings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HostAndCheckTest {

    @TempDir
    Path folder;

    @Test
    void theTestHostReachesOnlyTheConfiguredAddress() throws Exception {
        try (StubTool tool = new StubTool();
             TestHost host = TestHost.forSettings(new FakeDownloadPlugin(new FakeTool()).settingFields(),
                     new Settings(Map.of("url", tool.address().toString())))) {
            tool.on("GET", "/version", request -> StubTool.Response.ok("5"));

            HttpResponse<String> answer = host.http().send(HttpRequest.newBuilder(tool.address().resolve("/version")).build(),
                    HttpResponse.BodyHandlers.ofString());

            assertEquals("5", answer.body());
            assertEquals("/version", tool.requests().getFirst().path());
            assertThrows(SecurityException.class, () -> host.http().send(HttpRequest.newBuilder(URI.create("http://other.invalid/")).build(),
                    HttpResponse.BodyHandlers.ofString()));
        }
    }

    @Test
    void theCheckNamesWhatIsWrongWithAJar() throws IOException {
        String descriptor = """
                {"id": "example", "version": "1.0.0", "apiLevel": {"min": 1, "max": 1}, "mainClass": "a.Missing", "publisher": "p",
                 "name": {"en": "n", "cs": "n"}, "description": {"en": "d", "cs": "d"}, "accepts": ["MAGNET"], "capabilities": []}
                """;

        byte[] good = descriptor.getBytes(StandardCharsets.UTF_8);
        assertTrue(check(Map.of()).getFirst().startsWith("no META-INF"));
        assertTrue(check(Map.of(PluginDescriptor.PATH, "{}".getBytes(StandardCharsets.UTF_8))).getFirst().contains("apiLevel"));
        assertTrue(check(Map.of(PluginDescriptor.PATH, good)).getFirst().startsWith("mainClass does not load"));
        assertTrue(check(Map.of(PluginDescriptor.PATH, good, "org/slf4j/Logger.class", new byte[0])).getFirst().startsWith("bundles"));
    }

    @Test
    void theCheckAcceptsAGoodJar() throws IOException {
        String descriptor = """
                {"id": "sample", "version": "1.0.0", "apiLevel": {"min": 1, "max": 1}, "mainClass": "sample.SamplePlugin", "publisher": "p",
                 "name": {"en": "n", "cs": "n"}, "description": {"en": "d", "cs": "d"}, "accepts": ["MAGNET"], "capabilities": []}
                """;
        try (InputStream code = getClass().getResourceAsStream("/sample/SamplePlugin.class")) {
            assertEquals(List.of(), check(Map.of(PluginDescriptor.PATH, descriptor.getBytes(StandardCharsets.UTF_8), "sample/SamplePlugin.class",
                    code.readAllBytes())));
        }
    }

    private List<String> check(Map<String, byte[]> entries) throws IOException {
        Path jar = Files.createTempFile(folder, "plugin", ".jar");
        try (OutputStream out = Files.newOutputStream(jar); JarOutputStream zip = new JarOutputStream(out)) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                zip.putNextEntry(new JarEntry(entry.getKey()));
                zip.write(entry.getValue());
            }
        }
        return DescriptorCheck.check(jar);
    }
}
