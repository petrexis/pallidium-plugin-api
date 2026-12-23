package cz.petrexis.pallidium.plugin;

import java.util.Objects;

/**
 * @param input  what to look at
 * @param jobTag a name the host gives to one request only, {@code [A-Za-z0-9-]{1,64}}; use it for the tool's package, tag or label
 * @param folder the request's own folder <em>as the tool names it</em> (it may be another machine or a container); not yet existing
 */
public record ProbeRequest(Input input, String jobTag, String folder) {

    public ProbeRequest {
        Objects.requireNonNull(input, "input");
        if (jobTag == null || !jobTag.matches("[A-Za-z0-9-]{1,64}")) {
            throw new IllegalArgumentException("bad job tag");
        }
        if (folder == null || folder.isBlank()) {
            throw new IllegalArgumentException("no folder");
        }
    }
}
