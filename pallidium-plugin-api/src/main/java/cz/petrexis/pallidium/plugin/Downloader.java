package cz.petrexis.pallidium.plugin;

/**
 * One instance of a tool. All methods are safe to call from several threads for different requests.
 *
 * <p>Rules every implementation keeps (the test kit's contract checks them):
 * <ul>
 * <li>A handle stays valid across a restart of the host and of the plug-in, until {@link #release} or {@link #cancel}.</li>
 * <li>Every call can be repeated: the host may not know whether an earlier one arrived.</li>
 * <li>A request the plug-in did not create is never changed or removed.</li>
 * <li>After {@link ProblemCode#LOGIN_REFUSED} or {@link ProblemCode#BANNED} no further login is tried by this instance: tools lock the address out.</li>
 * <li>Messages of exceptions and problems hold no password, key or link.</li>
 * </ul>
 * A call on a handle the tool no longer knows throws {@link ProblemCode#NOT_FOUND}, except {@link #cancel} and {@link #release}, which succeed.
 */
public interface Downloader extends AutoCloseable {

    /** Is the tool reachable, which version, where does it save, what is wrong. Never throws for a fault of the tool or of the settings. */
    CheckResult check();

    /**
     * Puts the input into the tool without downloading it. Calling again with the same job tag gives a handle of the same request and adds nothing.
     * May return before the tool has accepted the input; {@link #poll} tells.
     *
     * @throws DownloaderException for example {@link ProblemCode#ALREADY_IN_TOOL}, {@link ProblemCode#BAD_INPUT}, {@link ProblemCode#INPUT_NOT_SUPPORTED}
     */
    Handle probe(ProbeRequest request) throws DownloaderException;

    /** How far the probe is. The host gives up after its own timeout and then calls {@link #cancel}. */
    ProbeStatus poll(Handle handle) throws DownloaderException;

    /** Downloads the selected files. */
    void start(Handle handle, StartRequest request) throws DownloaderException;

    /** Before {@link #start}: {@link DownloadStatus.State#QUEUED} with nothing done and no files. */
    DownloadStatus status(Handle handle) throws DownloaderException;

    /** Stops the request and removes it from the tool, with what it downloaded if {@code deleteFiles}. The host removes the job folder itself. */
    void cancel(Handle handle, boolean deleteFiles) throws DownloaderException;

    /** Removes the request from the tool and keeps the files. */
    void release(Handle handle) throws DownloaderException;

    /** Frees what the instance holds; requests stay in the tool. */
    @Override
    default void close() {
    }
}
