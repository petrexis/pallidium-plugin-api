package cz.petrexis.pallidium.plugin.testkit;

import cz.petrexis.pallidium.plugin.ApiLevel;
import cz.petrexis.pallidium.plugin.DownloadPlugin;
import cz.petrexis.pallidium.plugin.PluginDescriptor;
import cz.petrexis.pallidium.plugin.SettingField;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;

/**
 * The check a plug-in's build runs on its finished JAR: descriptor, main class loaded the way a host loads it (only the JDK, the API and slf4j besides
 * the JAR), setting fields, and nothing bundled that the host provides.
 */
public final class DescriptorCheck {

    private static final Pattern PROVIDED = Pattern.compile("(cz/petrexis/pallidium/plugin/(testkit/)?[^/]+|org/slf4j/.+)\\.class");
    private static final String API_PACKAGE = "cz.petrexis.pallidium.plugin";

    private DescriptorCheck() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("usage: DescriptorCheck <plugin.jar>");
            System.exit(2);
        }
        List<String> problems = check(Path.of(args[0]));
        problems.forEach(System.err::println);
        System.exit(problems.isEmpty() ? 0 : 1);
    }

    /** @return what is wrong; empty when the JAR would be accepted */
    public static List<String> check(Path jar) throws IOException {
        List<String> problems = new ArrayList<>();
        PluginDescriptor descriptor;
        try (JarFile file = new JarFile(jar.toFile())) {
            file.stream().map(ZipEntry::getName).filter(name -> PROVIDED.matcher(name).matches()).findFirst()
                    .ifPresent(name -> problems.add("bundles a class the host provides: " + name));
            ZipEntry entry = file.getEntry(PluginDescriptor.PATH);
            if (entry == null) {
                problems.add("no " + PluginDescriptor.PATH);
                return problems;
            }
            try (InputStream in = file.getInputStream(entry)) {
                descriptor = PluginDescriptor.parseStrictly(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IllegalArgumentException e) {
                problems.add(e.getMessage());
                return problems;
            }
        }
        if (!descriptor.apiLevel().includes(ApiLevel.CURRENT)) {
            problems.add("apiLevel does not include " + ApiLevel.CURRENT + ", the level it is built with");
        }
        try (URLClassLoader loader = new URLClassLoader(new URL[]{jar.toUri().toURL()}, new HostClasses())) {
            Class<?> main = Class.forName(descriptor.mainClass(), true, loader);
            if (!DownloadPlugin.class.isAssignableFrom(main)) {
                problems.add("mainClass does not implement DownloadPlugin");
                return problems;
            }
            List<SettingField> fields = ((DownloadPlugin) main.getConstructor().newInstance()).settingFields();
            if (fields.stream().map(SettingField::key).distinct().count() != fields.size()) {
                problems.add("two setting fields share a key");
            }
            if (fields.stream().noneMatch(SettingField::address)) {
                problems.add("no address field: the plug-in could reach nothing");
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            problems.add("mainClass does not load: " + e);
        }
        return problems;
    }

    /** The parent of the plug-in's class loader: the JDK, the API package (not its subpackages) and slf4j. */
    private static final class HostClasses extends ClassLoader {

        HostClasses() {
            super(ClassLoader.getPlatformClassLoader());
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            int dot = name.lastIndexOf('.');
            if (name.startsWith("org.slf4j.") || dot > 0 && name.substring(0, dot).equals(API_PACKAGE)) {
                return Class.forName(name, false, DownloadPlugin.class.getClassLoader());
            }
            return super.loadClass(name, resolve);
        }
    }
}
