package cz.petrexis.pallidium.plugin;

import java.util.Objects;

/**
 * A text shown to a person, in English and Czech.
 *
 * @param en English
 * @param cs Czech
 */
public record Label(String en, String cs) {

    public Label {
        Objects.requireNonNull(en, "en");
        Objects.requireNonNull(cs, "cs");
        if (en.isBlank() || cs.isBlank()) {
            throw new IllegalArgumentException("a label needs both languages");
        }
    }
}
