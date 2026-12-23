package cz.petrexis.pallidium.plugin;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

/**
 * The state of a started request. Numbers count the selected files only.
 *
 * @param state      see {@link State}
 * @param bytesDone  downloaded
 * @param bytesTotal empty when unknown
 * @param speed      bytes per second
 * @param etaSeconds time left
 * @param attention  why a person is needed; present exactly in {@link State#NEEDS_ATTENTION}
 * @param detail     the tool's own words for a person, never read by the host, may be localised
 * @param files      the listed files that are selected; files the tool extracted are not here
 */
public record DownloadStatus(State state, long bytesDone, OptionalLong bytesTotal, OptionalLong speed, OptionalLong etaSeconds, Optional<Attention> attention,
                             Optional<String> detail, List<FileStatus> files) {

    public enum State {
        /** Waiting in the tool. */
        QUEUED,
        /** Including a momentary lack of sources; the host times stalls. */
        DOWNLOADING,
        /** Downloaded, the tool is still extracting or moving. */
        EXTRACTING,
        NEEDS_ATTENTION,
        /** Everything is downloaded and the tool no longer writes. */
        COMPLETE,
        /** Nothing more will happen and not all selected files arrived. */
        FAILED
    }

    public enum Attention {
        CAPTCHA,
        ACCOUNT,
        /** Only when the tool itself gave up making progress. */
        STALLED,
        ERROR,
        DISK_SPACE,
        /** The archive password is missing or wrong. */
        PASSWORD
    }

    public record FileStatus(String id, String path, long bytesDone, OptionalLong size, State state) {
        public FileStatus {
            Objects.requireNonNull(id, "id");
            Paths.requireRelative(path);
            Objects.requireNonNull(size, "size");
            Objects.requireNonNull(state, "state");
        }
    }

    public DownloadStatus {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(bytesTotal, "bytesTotal");
        Objects.requireNonNull(speed, "speed");
        Objects.requireNonNull(etaSeconds, "etaSeconds");
        Objects.requireNonNull(detail, "detail");
        files = List.copyOf(files);
        if (attention.isPresent() != (state == State.NEEDS_ATTENTION)) {
            throw new IllegalArgumentException("attention belongs to NEEDS_ATTENTION");
        }
    }
}
