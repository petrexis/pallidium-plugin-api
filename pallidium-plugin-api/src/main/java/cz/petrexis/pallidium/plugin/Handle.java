package cz.petrexis.pallidium.plugin;

import java.util.Objects;

/**
 * How the plug-in finds its request again. The host stores the value and never reads it.
 *
 * @param value anything the plug-in needs, at most 4000 characters, no secrets
 */
public record Handle(String value) {

    public Handle {
        Objects.requireNonNull(value, "value");
        if (value.isEmpty() || value.length() > 4000) {
            throw new IllegalArgumentException("a handle has 1 to 4000 characters");
        }
    }
}
