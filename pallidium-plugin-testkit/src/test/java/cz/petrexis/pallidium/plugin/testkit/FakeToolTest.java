package cz.petrexis.pallidium.plugin.testkit;

import cz.petrexis.pallidium.plugin.DownloadStatus;
import cz.petrexis.pallidium.plugin.DownloaderException;
import cz.petrexis.pallidium.plugin.Handle;
import cz.petrexis.pallidium.plugin.Input;
import cz.petrexis.pallidium.plugin.ProbeRequest;
import cz.petrexis.pallidium.plugin.ProblemCode;
import cz.petrexis.pallidium.plugin.StartRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FakeToolTest {

    @TempDir
    Path disk;

    @Test
    void anArchiveNeedsItsPasswordAndLeavesUnlistedFiles() throws Exception {
        FakeTool tool = new FakeTool(disk::resolve);
        tool.pendingPolls(0);
        tool.requireArchivePassword("pw");
        Input input = new Input.Magnet("magnet:?a");
        tool.offer(input, List.of(new FakeFile("Show.zip", 10)));
        FakeDownloader downloader = new FakeDownloader(tool);
        Handle handle = downloader.probe(new ProbeRequest(input, "job", "f"));
        tool.extracts("job", List.of(new FakeFile("Show/01.mkv", 5)));

        downloader.start(handle, new StartRequest(Set.of("Show.zip"), Optional.empty()));
        tool.finish("job");
        assertEquals(Optional.of(DownloadStatus.Attention.PASSWORD), downloader.status(handle).attention());
        downloader.start(handle, new StartRequest(Set.of("Show.zip"), Optional.of("pw")));
        tool.extracting("job", true);
        assertEquals(DownloadStatus.State.EXTRACTING, downloader.status(handle).state());
        tool.extracting("job", false);

        DownloadStatus done = downloader.status(handle);
        assertEquals(DownloadStatus.State.COMPLETE, done.state());
        assertEquals(1, done.files().size());
        assertTrue(Files.isRegularFile(disk.resolve("f/Show/01.mkv")));
        tool.disappear("job");
        assertEquals(ProblemCode.NOT_FOUND, assertThrows(DownloaderException.class, () -> downloader.status(handle)).code());
    }
}
