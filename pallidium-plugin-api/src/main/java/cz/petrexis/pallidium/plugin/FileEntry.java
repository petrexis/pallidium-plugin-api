package cz.petrexis.pallidium.plugin;

import java.util.Objects;
import java.util.OptionalLong;

/**
 * One file the input holds.
 *
 * @param id           stable for the life of the request, unique in it; what {@link StartRequest} names
 * @param path         relative to the job folder, {@code /} separated, never leaving it
 * @param size         bytes, empty when the tool does not know
 * @param availability whether it can be fetched
 */
public record FileEntry(String id, String path, OptionalLong size, Availability availability) {

    public enum Availability {
        ONLINE,
        OFFLINE,
        /** Cannot be fetched without an account at its host. */
        NEEDS_ACCOUNT,
        UNKNOWN
    }

    public FileEntry {
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("no file id");
        }
        Paths.requireRelative(path);
        Objects.requireNonNull(size, "size");
        Objects.requireNonNull(availability, "availability");
    }
}
