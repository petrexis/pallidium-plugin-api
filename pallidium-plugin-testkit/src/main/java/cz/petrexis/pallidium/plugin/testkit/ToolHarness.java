package cz.petrexis.pallidium.plugin.testkit;

import cz.petrexis.pallidium.plugin.Capability;
import cz.petrexis.pallidium.plugin.Downloader;
import cz.petrexis.pallidium.plugin.Input;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;

/**
 * What {@link DownloaderContract} needs to drive one plug-in: the downloader and a hand on the tool behind it (a {@link StubTool} with recorded answers,
 * or the real tool). The optional methods answer false when the harness cannot arrange the situation; the test is then skipped.
 */
public interface ToolHarness extends AutoCloseable {

    /** A new instance over the same tool with the same settings; a second call stands for a restart. */
    Downloader newDownloader() throws Exception;

    /** An input the tool can fetch: at least two files when the tool selects files, else at least one. */
    Input input();

    /** The folder of a request as the tool names it. */
    String folder(String jobTag);

    Set<Capability> capabilities();

    /** Lets the tool make progress; a real tool sleeps a moment here. */
    void advance() throws Exception;

    long bytesDownloaded(String jobTag) throws Exception;

    /** The downloaded files in the request's folder, relative and {@code /} separated; empty when there is none. */
    Set<String> files(String jobTag) throws Exception;

    /** The archive password the input needs. */
    default Optional<String> password() {
        return Optional.empty();
    }

    /** Puts the input into the tool as a person would, without the plug-in. */
    default boolean addByHand(Input input) throws Exception {
        return false;
    }

    /** Whether what {@link #addByHand} added is still there. */
    default boolean hasByHand(Input input) throws Exception {
        return false;
    }

    default boolean makeUnreachable() throws Exception {
        return false;
    }

    /** From now on the tool refuses the login. */
    default boolean rejectLogin() throws Exception {
        return false;
    }

    default int loginAttempts() throws Exception {
        return 0;
    }

    /** Passwords and keys of the settings: none may appear in a message. */
    default Set<String> secrets() {
        return Set.of();
    }

    @Override
    default void close() throws IOException {
    }
}
