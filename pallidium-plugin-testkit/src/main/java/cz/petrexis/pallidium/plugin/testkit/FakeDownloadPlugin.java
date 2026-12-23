package cz.petrexis.pallidium.plugin.testkit;

import cz.petrexis.pallidium.plugin.DownloadPlugin;
import cz.petrexis.pallidium.plugin.Downloader;
import cz.petrexis.pallidium.plugin.HostServices;
import cz.petrexis.pallidium.plugin.Label;
import cz.petrexis.pallidium.plugin.SettingField;
import cz.petrexis.pallidium.plugin.Settings;

import java.util.List;

/** A plug-in over a {@link FakeTool}, with settings of the usual kinds, for testing a host. */
public final class FakeDownloadPlugin implements DownloadPlugin {

    private final FakeTool tool;

    public FakeDownloadPlugin(FakeTool tool) {
        this.tool = tool;
    }

    @Override
    public List<SettingField> settingFields() {
        return List.of(SettingField.address("url", new Label("Address", "Adresa")).asRequired().withDefault("http://localhost:8080"),
                SettingField.text("username", new Label("User name", "Uživatelské jméno")),
                SettingField.secret("password", new Label("Password", "Heslo")));
    }

    @Override
    public Downloader create(Settings settings, HostServices host) {
        return new FakeDownloader(tool);
    }
}
