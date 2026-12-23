package cz.petrexis.pallidium.plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** The stored values of one instance, secrets in clear. {@link #toString()} shows no value. */
public final class Settings {

    private final Map<String, String> values;

    public Settings(Map<String, String> values) {
        Map<String, String> copy = new HashMap<>();
        values.forEach((key, value) -> {
            if (value != null && !value.isEmpty()) {
                copy.put(key, value);
            }
        });
        this.values = Map.copyOf(copy);
    }

    public Optional<String> text(String key) {
        return Optional.ofNullable(values.get(key));
    }

    public long number(String key, long fallback) {
        return text(key).map(value -> Long.parseLong(value.trim())).orElse(fallback);
    }

    public boolean flag(String key, boolean fallback) {
        return text(key).map(Boolean::parseBoolean).orElse(fallback);
    }

    @Override
    public String toString() {
        return "Settings" + values.keySet();
    }
}
