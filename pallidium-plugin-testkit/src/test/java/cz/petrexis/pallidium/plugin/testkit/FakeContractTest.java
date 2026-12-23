package cz.petrexis.pallidium.plugin.testkit;

import cz.petrexis.pallidium.plugin.Capability;
import cz.petrexis.pallidium.plugin.Downloader;
import cz.petrexis.pallidium.plugin.Input;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The contract against the fake, with files on disk; it is also the example of a harness. */
class FakeContractTest extends DownloaderContract {

    @TempDir
    Path disk;

    @Override
    protected ToolHarness harness() {
        FakeTool tool = new FakeTool(disk::resolve);
        Input input = new Input.Magnet("magnet:?xt=urn:btih:0000000000000000000000000000000000000000");
        return new ToolHarness() {
            public Downloader newDownloader() {
                return new FakeDownloader(tool);
            }

            public Input input() {
                return input;
            }

            public String folder(String jobTag) {
                return "jobs/" + jobTag;
            }

            public Set<Capability> capabilities() {
                return Set.of(Capability.SELECT_FILES);
            }

            public void advance() {
                tool.advance();
            }

            public long bytesDownloaded(String jobTag) {
                return tool.bytesDownloaded(jobTag);
            }

            public Set<String> files(String jobTag) throws IOException {
                Path root = disk.resolve(folder(jobTag));
                if (!Files.isDirectory(root)) {
                    return Set.of();
                }
                try (Stream<Path> walk = Files.walk(root)) {
                    return walk.filter(Files::isRegularFile).map(file -> root.relativize(file).toString().replace('\\', '/')).collect(Collectors.toSet());
                }
            }

            public boolean addByHand(Input added) {
                tool.addByHand(added);
                return true;
            }

            public boolean hasByHand(Input added) {
                return tool.hasByHand(added);
            }

            public boolean makeUnreachable() {
                tool.unreachable(true);
                return true;
            }

            public boolean rejectLogin() {
                tool.rejectLogin(true);
                return true;
            }

            public int loginAttempts() {
                return tool.loginAttempts();
            }
        };
    }
}
