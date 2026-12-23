package cz.petrexis.pallidium.plugin;

import java.util.List;
import java.util.Objects;

/**
 * One field of the settings of a downloader instance; the host builds its form from these.
 *
 * @param key          the key in {@link Settings}, {@code [a-z][a-zA-Z0-9]*}
 * @param type         the kind of input
 * @param label        the field's name
 * @param help         an explanation below the field, or null
 * @param required     whether the host refuses to save without a value
 * @param defaultValue the value the form starts with, as {@link Settings} holds it, or null
 * @param choices      the options of a {@link Type#CHOICE}, else empty
 * @param address      true for a {@link Type#TEXT} field that holds the URL of the tool: the host's HTTP client reaches the addresses of these fields only
 */
public record SettingField(String key, Type type, Label label, Label help, boolean required, String defaultValue, List<Choice> choices, boolean address) {

    public enum Type {
        TEXT,
        /** Stored encrypted and never shown again. */
        SECRET,
        /** A whole number, in decimal. */
        NUMBER,
        /** {@code true} or {@code false}. */
        SWITCH,
        /** The value of one of {@link #choices()}. */
        CHOICE
    }

    public record Choice(String value, Label label) {
        public Choice {
            Objects.requireNonNull(value, "value");
            Objects.requireNonNull(label, "label");
        }
    }

    public SettingField {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(label, "label");
        choices = List.copyOf(choices);
        if (key == null || !key.matches("[a-z][a-zA-Z0-9]{0,39}")) {
            throw new IllegalArgumentException("bad setting key: " + key);
        }
        if ((type == Type.CHOICE) == choices.isEmpty()) {
            throw new IllegalArgumentException("choices belong to CHOICE fields, and a CHOICE needs them: " + key);
        }
        if (address && type != Type.TEXT) {
            throw new IllegalArgumentException("an address is a TEXT field: " + key);
        }
        if (type == Type.SECRET && defaultValue != null) {
            throw new IllegalArgumentException("a secret has no default: " + key);
        }
    }

    private static SettingField of(String key, Type type, Label label) {
        return new SettingField(key, type, label, null, false, null, List.of(), false);
    }

    public static SettingField text(String key, Label label) {
        return of(key, Type.TEXT, label);
    }

    public static SettingField address(String key, Label label) {
        return new SettingField(key, Type.TEXT, label, null, false, null, List.of(), true);
    }

    public static SettingField secret(String key, Label label) {
        return of(key, Type.SECRET, label);
    }

    public static SettingField number(String key, Label label) {
        return of(key, Type.NUMBER, label);
    }

    public static SettingField toggle(String key, Label label) {
        return of(key, Type.SWITCH, label);
    }

    public static SettingField choice(String key, Label label, List<Choice> choices) {
        return new SettingField(key, Type.CHOICE, label, null, false, null, choices, false);
    }

    public SettingField asRequired() {
        return new SettingField(key, type, label, help, true, defaultValue, choices, address);
    }

    public SettingField withHelp(Label text) {
        return new SettingField(key, type, label, text, required, defaultValue, choices, address);
    }

    public SettingField withDefault(String value) {
        return new SettingField(key, type, label, help, required, value, choices, address);
    }
}
