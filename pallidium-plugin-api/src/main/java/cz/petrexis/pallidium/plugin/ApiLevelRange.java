package cz.petrexis.pallidium.plugin;

/**
 * A range of API levels, both ends included. A plug-in states the levels it works with, a host the levels it supports; the host loads a plug-in
 * when the two ranges share a level.
 *
 * @param min the lowest level
 * @param max the highest level, not below {@code min}
 */
public record ApiLevelRange(int min, int max) {

    public ApiLevelRange {
        if (min < 1 || max < min) {
            throw new IllegalArgumentException("API level range needs 1 <= min <= max");
        }
    }

    public static ApiLevelRange only(int level) {
        return new ApiLevelRange(level, level);
    }

    public boolean includes(int level) {
        return level >= min && level <= max;
    }

    public boolean overlaps(ApiLevelRange other) {
        return min <= other.max && other.min <= max;
    }
}
