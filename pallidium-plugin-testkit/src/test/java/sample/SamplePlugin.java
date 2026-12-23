package sample;

import cz.petrexis.pallidium.plugin.DownloadPlugin;
import cz.petrexis.pallidium.plugin.Downloader;
import cz.petrexis.pallidium.plugin.HostServices;
import cz.petrexis.pallidium.plugin.Label;
import cz.petrexis.pallidium.plugin.SettingField;
import cz.petrexis.pallidium.plugin.Settings;

import java.util.List;

/** The smallest plug-in the package check accepts. */
public class SamplePlugin implements DownloadPlugin {

    @Override
    public List<SettingField> settingFields() {
        return List.of(SettingField.address("url", new Label("Address", "Adresa")));
    }

    @Override
    public Downloader create(Settings settings, HostServices host) {
        throw new UnsupportedOperationException();
    }
}
