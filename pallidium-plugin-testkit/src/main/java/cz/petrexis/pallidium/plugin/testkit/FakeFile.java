package cz.petrexis.pallidium.plugin.testkit;

/**
 * @param path relative to the job folder, {@code /} separated
 * @param size bytes; keep them small when the fake writes files
 */
public record FakeFile(String path, long size) {
}
