package cz.petrexis.pallidium.plugin;

import org.slf4j.Logger;

import java.nio.file.Path;
import java.time.Clock;

/** What the host gives an instance. A plug-in uses these and no sockets, clients or folders of its own. */
public interface HostServices {

    /** Reaches the addresses of the instance ({@link SettingField#address()}) and nothing else. */
    PluginHttpClient http();

    /** Never write a password, a key, a cookie or a link to it. */
    Logger logger();

    Clock clock();

    /** A folder of this instance for scratch files; it may be emptied between restarts. Downloaded files are not the plug-in's business. */
    Path temporaryDirectory();
}
