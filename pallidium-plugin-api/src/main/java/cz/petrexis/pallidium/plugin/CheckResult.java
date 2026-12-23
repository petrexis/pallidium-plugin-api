package cz.petrexis.pallidium.plugin;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * @param version        the tool's version as it says it
 * @param downloadFolder the tool's default download folder, as the tool names it
 * @param problems       empty when the instance is usable
 */
public record CheckResult(Optional<String> version, Optional<String> downloadFolder, List<Problem> problems) {

    public CheckResult {
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(downloadFolder, "downloadFolder");
        problems = List.copyOf(problems);
    }

    public static CheckResult failed(ProblemCode code, String message) {
        return new CheckResult(Optional.empty(), Optional.empty(), List.of(new Problem(code, message)));
    }

    public boolean ok() {
        return problems.isEmpty();
    }
}
