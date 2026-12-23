package cz.petrexis.pallidium.plugin;

import java.util.Optional;
import java.util.Set;

/**
 * @param fileIds  the files to download, not empty. A tool without {@link Capability#SELECT_FILES} gets all of them.
 * @param password the archive password, for a tool that {@link Capability#EXTRACTS_ARCHIVES}
 */
public record StartRequest(Set<String> fileIds, Optional<String> password) {

    public StartRequest {
        fileIds = Set.copyOf(fileIds);
        if (fileIds.isEmpty()) {
            throw new IllegalArgumentException("nothing selected");
        }
        password = password.filter(value -> !value.isEmpty());
    }

    @Override
    public String toString() {
        return "StartRequest[files=" + fileIds.size() + ", password=" + password.isPresent() + "]";
    }
}
