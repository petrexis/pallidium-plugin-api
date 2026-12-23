package cz.petrexis.pallidium.plugin;

import java.util.List;
import java.util.Objects;

/** The answer of {@link Downloader#poll}. */
public sealed interface ProbeStatus {

    record Pending() implements ProbeStatus {
    }

    /** The list is complete and not empty. */
    record Ready(List<FileEntry> files) implements ProbeStatus {
        public Ready {
            files = List.copyOf(files);
            if (files.isEmpty()) {
                throw new IllegalArgumentException("ready needs files");
            }
        }
    }

    /** The tool will not produce a list; the problem says why. */
    record Failed(Problem problem) implements ProbeStatus {
        public Failed {
            Objects.requireNonNull(problem, "problem");
        }
    }
}
