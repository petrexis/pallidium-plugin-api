package cz.petrexis.pallidium.plugin;

import java.util.List;

/**
 * The main class of a plug-in: public, with a public constructor without parameters. It holds no state; name, inputs and capabilities are in the
 * package descriptor.
 */
public interface DownloadPlugin {

    /** The fields of an instance, in the order of the form. */
    List<SettingField> settingFields();

    /**
     * One configured instance. No network access and no failure for wrong values here: {@link Downloader#check()} reports them.
     * The host creates a new instance whenever the settings change or a person tests the connection, and closes the old one.
     */
    Downloader create(Settings settings, HostServices host);
}
