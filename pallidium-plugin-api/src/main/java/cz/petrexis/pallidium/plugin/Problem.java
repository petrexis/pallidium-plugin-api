package cz.petrexis.pallidium.plugin;

import java.util.Objects;

/**
 * @param code    what is wrong
 * @param message short English detail for the owner of the host, without secrets and links, at most 500 characters
 */
public record Problem(ProblemCode code, String message) {

    public Problem {
        Objects.requireNonNull(code, "code");
        message = Objects.requireNonNullElse(message, "");
        if (message.length() > 500) {
            message = message.substring(0, 500);
        }
    }
}
