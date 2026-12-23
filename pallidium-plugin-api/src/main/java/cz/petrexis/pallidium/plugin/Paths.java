package cz.petrexis.pallidium.plugin;

final class Paths {

    private Paths() {
    }

    static void requireRelative(String path) {
        if (path == null || path.isEmpty() || path.startsWith("/") || path.contains("\\") || path.matches("[A-Za-z]:.*")) {
            throw new IllegalArgumentException("a path is relative to the job folder and '/' separated");
        }
        for (String part : path.split("/", -1)) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) {
                throw new IllegalArgumentException("a path has no empty, '.' or '..' part");
            }
        }
    }
}
