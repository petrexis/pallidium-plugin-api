package cz.petrexis.pallidium.plugin;

/** A call that failed; see {@link ProblemCode}. */
public class DownloaderException extends Exception {

    private static final long serialVersionUID = 1L;

    private final ProblemCode code;

    public DownloaderException(ProblemCode code, String message) {
        this(code, message, null);
    }

    public DownloaderException(ProblemCode code, String message, Throwable cause) {
        super(message, cause);
        this.code = java.util.Objects.requireNonNull(code, "code");
    }

    public ProblemCode code() {
        return code;
    }

    public Problem problem() {
        return new Problem(code, getMessage());
    }
}
