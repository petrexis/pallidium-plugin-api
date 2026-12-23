package cz.petrexis.pallidium.plugin;

/** What a tool can do; declared in the package descriptor. */
public enum Capability {
    /** The files to download can be chosen. Without it the host selects all of them. */
    SELECT_FILES,
    /**
     * The tool extracts archives by itself and takes {@link StartRequest#password()}. An archive is listed as one file, its contents are unknown until it is
     * extracted, and the extracted files are never listed: the host reads the job folder.
     */
    EXTRACTS_ARCHIVES,
    /** The file list exists only after the tool has fetched something, so {@link Downloader#poll} may answer pending for a while. */
    NEEDS_PROBE
}
