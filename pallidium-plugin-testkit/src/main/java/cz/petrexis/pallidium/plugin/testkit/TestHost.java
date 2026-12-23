package cz.petrexis.pallidium.plugin.testkit;

import cz.petrexis.pallidium.plugin.HostServices;
import cz.petrexis.pallidium.plugin.PluginHttpClient;
import cz.petrexis.pallidium.plugin.SettingField;
import cz.petrexis.pallidium.plugin.Settings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** The host services for tests: a real HTTP client with the host's address limit, a clock that moves on demand and a temporary folder. */
public final class TestHost implements HostServices, AutoCloseable {

    private final List<URI> addresses;
    private final HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(5)).build();
    private final TestClock clock = new TestClock();
    private final Path folder;

    public TestHost(List<URI> addresses) {
        this.addresses = List.copyOf(addresses);
        try {
            folder = Files.createTempDirectory("plugin-test");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** As the host does: the values of the address fields are what the plug-in may reach. */
    public static TestHost forSettings(List<SettingField> fields, Settings settings) {
        return new TestHost(fields.stream().filter(SettingField::address).flatMap(field -> settings.text(field.key()).stream()).map(URI::create).toList());
    }

    public void advanceTime(Duration duration) {
        clock.now = clock.now.plus(duration);
    }

    @Override
    public PluginHttpClient http() {
        return new PluginHttpClient() {
            @Override
            public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> body) throws IOException, InterruptedException {
                URI target = request.uri();
                if (addresses.stream().noneMatch(address -> sameOrigin(address, target))) {
                    throw new SecurityException("not an address of this instance: " + target.getScheme() + "://" + target.getAuthority());
                }
                return client.send(request, body);
            }
        };
    }

    private static boolean sameOrigin(URI allowed, URI target) {
        return allowed.getScheme().equalsIgnoreCase(target.getScheme()) && allowed.getHost().equalsIgnoreCase(target.getHost()) && port(allowed) == port(target);
    }

    private static int port(URI uri) {
        if (uri.getPort() >= 0) {
            return uri.getPort();
        }
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    @Override
    public Logger logger() {
        return LoggerFactory.getLogger("plugin");
    }

    @Override
    public Clock clock() {
        return clock;
    }

    @Override
    public Path temporaryDirectory() {
        return folder;
    }

    @Override
    public void close() {
        client.close();
        try (Stream<Path> files = Files.walk(folder)) {
            files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static final class TestClock extends Clock {
        private volatile Instant now = Instant.parse("2030-01-01T00:00:00Z");

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(now, zone);
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
