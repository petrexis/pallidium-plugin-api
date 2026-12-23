package cz.petrexis.pallidium.plugin;

/** Why something failed; the host translates the code, not the message. */
public enum ProblemCode {
    /** No answer from the tool. */
    UNREACHABLE,
    /** Wrong user, password or key. Never retried. */
    LOGIN_REFUSED,
    /** The tool locked this address out after failed logins. Never retried. */
    BANNED,
    /** The tool refuses the address it was called by (for example a port that is mapped to another one). */
    HOST_REFUSED,
    /** The tool cannot write its download folder. */
    FOLDER,
    /** The tool is too old or too new. */
    UNSUPPORTED_VERSION,
    /** A setting is missing or does not fit the others. */
    SETTINGS_INVALID,
    /** The tool cannot read the input. */
    BAD_INPUT,
    /** A kind of input this plug-in does not take. */
    INPUT_NOT_SUPPORTED,
    /** The tool already has this download, not made by this request. The host never cancels it. */
    ALREADY_IN_TOOL,
    /** The tool no longer knows the request. */
    NOT_FOUND,
    /** Anything else the tool did. */
    TOOL_ERROR;

    /** Whether the same call may succeed later without anyone changing anything. */
    public boolean isTransient() {
        return this == UNREACHABLE || this == TOOL_ERROR;
    }
}
