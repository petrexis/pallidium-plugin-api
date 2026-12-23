package cz.petrexis.pallidium.plugin.testkit;

import cz.petrexis.pallidium.plugin.Capability;
import cz.petrexis.pallidium.plugin.CheckResult;
import cz.petrexis.pallidium.plugin.DownloadStatus;
import cz.petrexis.pallidium.plugin.Downloader;
import cz.petrexis.pallidium.plugin.DownloaderException;
import cz.petrexis.pallidium.plugin.FileEntry;
import cz.petrexis.pallidium.plugin.Handle;
import cz.petrexis.pallidium.plugin.ProbeRequest;
import cz.petrexis.pallidium.plugin.ProbeStatus;
import cz.petrexis.pallidium.plugin.ProblemCode;
import cz.petrexis.pallidium.plugin.StartRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** The rules of {@link Downloader}, to run against a plug-in: extend it in the plug-in's tests and give it a {@link ToolHarness}. */
public abstract class DownloaderContract {

    private static final int ROUNDS = 300;
    private static final String TAG = "contract-1";

    private ToolHarness harness;
    private Downloader downloader;

    protected abstract ToolHarness harness() throws Exception;

    @BeforeEach
    void setUpHarness() throws Exception {
        harness = harness();
        downloader = harness.newDownloader();
    }

    @AfterEach
    void closeHarness() throws Exception {
        if (downloader != null) {
            downloader.close();
        }
        if (harness != null) {
            harness.close();
        }
    }

    @Test
    void checkSaysTheToolIsUsable() {
        CheckResult result = downloader.check();

        assertTrue(result.ok(), () -> result.problems().toString());
        assertTrue(result.downloadFolder().isPresent(), "the tool's default folder");
    }

    @Test
    void aProbeListsTheFilesAndDownloadsNothing() throws Exception {
        Handle handle = probe(TAG);
        List<FileEntry> files = awaitFiles(handle);

        assertEquals(files.size(), files.stream().map(FileEntry::id).distinct().count(), "ids are unique");
        assertEquals(0, harness.bytesDownloaded(TAG));
        assertEquals(0, downloader.status(handle).bytesDone());
    }

    @Test
    void aRepeatedProbeAddsNothing() throws Exception {
        List<FileEntry> first = awaitFiles(probe(TAG));

        assertEquals(first, awaitFiles(probe(TAG)));
    }

    @Test
    void theHandleSurvivesARestart() throws Exception {
        Handle handle = probe(TAG);
        List<FileEntry> files = awaitFiles(handle);
        downloader.close();
        downloader = harness.newDownloader();

        assertEquals(files, awaitFiles(new Handle(handle.value())));
    }

    @Test
    void onlyTheSelectedFilesArriveAndReleaseKeepsThem() throws Exception {
        Handle handle = probe(TAG);
        List<FileEntry> files = awaitFiles(handle);
        boolean selects = harness.capabilities().contains(Capability.SELECT_FILES);
        List<FileEntry> wanted = selects ? files.subList(0, 1) : files;
        StartRequest request = new StartRequest(wanted.stream().map(FileEntry::id).collect(Collectors.toSet()), harness.password());

        downloader.start(handle, request);
        downloader.start(handle, request);
        DownloadStatus done = awaitComplete(handle);

        Set<String> paths = wanted.stream().map(FileEntry::path).collect(Collectors.toSet());
        assertEquals(paths, done.files().stream().map(DownloadStatus.FileStatus::path).collect(Collectors.toSet()));
        downloader.release(handle);
        downloader.release(handle);
        assertTrue(harness.files(TAG).containsAll(paths), "kept");
        if (selects) {
            files.subList(1, files.size()).forEach(file -> assertFalse(paths(TAG).contains(file.path()), "not selected: " + file.path()));
        }
        assertEquals(ProblemCode.NOT_FOUND, assertThrows(DownloaderException.class, () -> downloader.status(handle)).code());
    }

    @Test
    void cancelRemovesTheFilesAndCanBeRepeated() throws Exception {
        Handle handle = probe(TAG);
        List<FileEntry> files = awaitFiles(handle);
        downloader.start(handle, new StartRequest(files.stream().map(FileEntry::id).collect(Collectors.toSet()), harness.password()));
        awaitComplete(handle);

        downloader.cancel(handle, true);
        downloader.cancel(handle, true);

        assertTrue(harness.files(TAG).isEmpty(), () -> "left: " + paths(TAG));
    }

    @Test
    void aDownloadMadeByHandIsReportedAndLeftAlone() throws Exception {
        assumeTrue(harness.addByHand(harness.input()));

        DownloaderException refused = assertThrows(DownloaderException.class, () -> {
            Handle handle = probe(TAG);
            for (int i = 0; i < ROUNDS; i++) {
                if (downloader.poll(handle) instanceof ProbeStatus.Failed failed) {
                    downloader.cancel(handle, true);
                    throw new DownloaderException(failed.problem().code(), failed.problem().message());
                }
                harness.advance();
            }
        });

        assertEquals(ProblemCode.ALREADY_IN_TOOL, refused.code());
        assertTrue(harness.hasByHand(harness.input()));
    }

    @Test
    void anUnreachableToolIsAProblemNotACrash() throws Exception {
        assumeTrue(harness.makeUnreachable());

        assertTrue(downloader.check().problems().stream().anyMatch(problem -> problem.code() == ProblemCode.UNREACHABLE));
        assertEquals(ProblemCode.UNREACHABLE, assertThrows(DownloaderException.class, () -> probe(TAG)).code());
    }

    @Test
    void aRefusedLoginIsNotRepeated() throws Exception {
        assumeTrue(harness.rejectLogin());
        downloader.close();
        downloader = harness.newDownloader();

        CheckResult first = downloader.check();
        DownloaderException second = assertThrows(DownloaderException.class, () -> probe(TAG));
        downloader.check();

        assertTrue(first.problems().stream().anyMatch(problem -> problem.code() == ProblemCode.LOGIN_REFUSED));
        assertEquals(ProblemCode.LOGIN_REFUSED, second.code());
        assertEquals(1, harness.loginAttempts());
        String messages = first.problems().toString() + second.getMessage();
        harness.secrets().forEach(secret -> assertFalse(messages.contains(secret), "a secret in a message"));
    }

    private Set<String> paths(String tag) {
        return assertDoesNotThrow(() -> harness.files(tag));
    }

    private Handle probe(String tag) throws DownloaderException {
        return downloader.probe(new ProbeRequest(harness.input(), tag, harness.folder(tag)));
    }

    private List<FileEntry> awaitFiles(Handle handle) throws Exception {
        for (int i = 0; i < ROUNDS; i++) {
            ProbeStatus status = downloader.poll(handle);
            if (status instanceof ProbeStatus.Ready ready) {
                return ready.files();
            }
            if (status instanceof ProbeStatus.Failed failed) {
                return fail("probe failed: " + failed.problem());
            }
            harness.advance();
        }
        return fail("no file list after " + ROUNDS + " rounds");
    }

    private DownloadStatus awaitComplete(Handle handle) throws Exception {
        DownloadStatus status = downloader.status(handle);
        for (int i = 0; i < ROUNDS && status.state() != DownloadStatus.State.COMPLETE; i++) {
            if (status.state() == DownloadStatus.State.FAILED || status.state() == DownloadStatus.State.NEEDS_ATTENTION) {
                return fail("download stopped: " + status.state() + " " + status.attention());
            }
            harness.advance();
            status = downloader.status(handle);
        }
        assertEquals(DownloadStatus.State.COMPLETE, status.state(), "after " + ROUNDS + " rounds");
        return status;
    }
}
