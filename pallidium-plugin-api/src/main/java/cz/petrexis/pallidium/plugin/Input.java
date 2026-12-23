package cz.petrexis.pallidium.plugin;

import java.net.URI;
import java.util.List;
import java.util.Objects;

/** What the person asked to download. {@code toString()} shows no link. */
public sealed interface Input {

    InputType type();

    record Links(List<URI> links) implements Input {
        public Links {
            links = List.copyOf(links);
            if (links.isEmpty()) {
                throw new IllegalArgumentException("no links");
            }
        }

        @Override
        public InputType type() {
            return InputType.LINKS;
        }

        @Override
        public String toString() {
            return "Links[" + links.size() + "]";
        }
    }

    record Magnet(String magnet) implements Input {
        public Magnet {
            if (!magnet.startsWith("magnet:")) {
                throw new IllegalArgumentException("not a magnet link");
            }
        }

        @Override
        public InputType type() {
            return InputType.MAGNET;
        }

        @Override
        public String toString() {
            return "Magnet";
        }
    }

    record TorrentFile(byte[] content) implements Input {
        public TorrentFile {
            content = Objects.requireNonNull(content, "content").clone();
        }

        @Override
        public byte[] content() {
            return content.clone();
        }

        @Override
        public InputType type() {
            return InputType.TORRENT;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof TorrentFile file && java.util.Arrays.equals(content, file.content);
        }

        @Override
        public int hashCode() {
            return java.util.Arrays.hashCode(content);
        }

        @Override
        public String toString() {
            return "TorrentFile[" + content.length + " bytes]";
        }
    }
}
