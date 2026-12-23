package cz.petrexis.pallidium.plugin;

/** What a request can consist of. */
public enum InputType {
    /** {@code http} and {@code https} links, including a link to a torrent file. */
    LINKS,
    /** One magnet link. */
    MAGNET,
    /** The bytes of one {@code .torrent} file. */
    TORRENT
}
