package cz.petrexis.pallidium.plugin;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The content of {@value #PATH} in a plug-in JAR. Its JSON schema is the resource {@value #SCHEMA_RESOURCE}.
 */
public record PluginDescriptor(String id, String version, ApiLevelRange apiLevel, String mainClass, String publisher, Label name, Label description,
                               Set<InputType> accepts, Set<Capability> capabilities) {

    public static final String PATH = "META-INF/pallidium-plugin.json";
    public static final String SCHEMA_RESOURCE = "/cz/petrexis/pallidium/plugin/pallidium-plugin.schema.json";

    private static final Pattern ID = Pattern.compile("[a-z][a-z0-9-]{1,39}");
    private static final Pattern VERSION = Pattern.compile("(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)(-[0-9A-Za-z.-]+)?");
    private static final Pattern CLASS_NAME = Pattern.compile("([A-Za-z_$][A-Za-z0-9_$]*\\.)*[A-Za-z_$][A-Za-z0-9_$]*");
    private static final Set<String> MEMBERS = Set.of("id", "version", "apiLevel", "mainClass", "publisher", "name", "description", "accepts", "capabilities");

    public PluginDescriptor {
        require(id != null && ID.matcher(id).matches(), "id");
        require(version != null && version.length() <= 40 && VERSION.matcher(version).matches(), "version");
        Objects.requireNonNull(apiLevel, "apiLevel");
        require(mainClass != null && CLASS_NAME.matcher(mainClass).matches(), "mainClass");
        require(publisher != null && !publisher.isBlank() && publisher.length() <= 100, "publisher");
        require(name != null && name.en().length() <= 100 && name.cs().length() <= 100, "name");
        require(description != null && description.en().length() <= 500 && description.cs().length() <= 500, "description");
        accepts = Set.copyOf(accepts);
        require(!accepts.isEmpty(), "accepts");
        capabilities = Set.copyOf(capabilities);
    }

    /**
     * Reads a descriptor the way a host does: unknown members and unknown values of {@code accepts} and {@code capabilities} are ignored, so that a
     * plug-in for a later level still loads.
     *
     * @throws IllegalArgumentException when it is not a usable descriptor; the message names the member
     */
    public static PluginDescriptor parse(String json) {
        return read(json, false);
    }

    /** As {@link #parse}, and refuses unknown members and values; for the build of a plug-in. */
    public static PluginDescriptor parseStrictly(String json) {
        return read(json, true);
    }

    private static PluginDescriptor read(String json, boolean strict) {
        Map<?, ?> root = object(Json.parse(json), "the descriptor");
        if (strict) {
            only(root, MEMBERS, "the descriptor");
        }
        Map<?, ?> level = object(root.get("apiLevel"), "apiLevel");
        if (strict) {
            only(level, Set.of("min", "max"), "apiLevel");
        }
        return new PluginDescriptor(string(root, "id"), string(root, "version"), new ApiLevelRange(integer(level.get("min")), integer(level.get("max"))),
                string(root, "mainClass"), string(root, "publisher"), label(root, "name", strict), label(root, "description", strict),
                values(root, "accepts", InputType.class, strict), values(root, "capabilities", Capability.class, strict));
    }

    private static Label label(Map<?, ?> root, String member, boolean strict) {
        Map<?, ?> value = object(root.get(member), member);
        if (strict) {
            only(value, Set.of("en", "cs"), member);
        }
        return new Label(string(value, "en"), string(value, "cs"));
    }

    private static <E extends Enum<E>> Set<E> values(Map<?, ?> root, String member, Class<E> type, boolean strict) {
        require(root.get(member) instanceof List<?>, member);
        Set<E> result = EnumSet.noneOf(type);
        List<String> unknown = new ArrayList<>();
        for (Object item : (List<?>) root.get(member)) {
            require(item instanceof String, member);
            boolean found = false;
            for (E constant : type.getEnumConstants()) {
                if (constant.name().equals(item)) {
                    result.add(constant);
                    found = true;
                }
            }
            if (!found) {
                unknown.add((String) item);
            }
        }
        require(!strict || unknown.isEmpty(), member + " (unknown " + unknown + ")");
        return result;
    }

    private static void only(Map<?, ?> object, Set<String> members, String where) {
        for (Object key : object.keySet()) {
            require(members.contains(key), where + " (unknown member " + key + ")");
        }
    }

    private static Map<?, ?> object(Object value, String member) {
        require(value instanceof Map<?, ?>, member);
        return (Map<?, ?>) value;
    }

    private static String string(Map<?, ?> object, String member) {
        require(object.get(member) instanceof String, member);
        return (String) object.get(member);
    }

    private static int integer(Object value) {
        require(value instanceof Long number && number >= 1 && number <= Integer.MAX_VALUE, "apiLevel");
        return ((Long) value).intValue();
    }

    private static void require(boolean condition, String member) {
        if (!condition) {
            throw new IllegalArgumentException("invalid plug-in descriptor: " + member);
        }
    }
}
