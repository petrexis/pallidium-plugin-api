# Writing a download-tool plug-in

A plug-in is **one JAR** with its dependencies inside, holding `META-INF/pallidium-plugin.json`. The Server loads it in a class loader of its own that
shows it the JDK, the plug-in API (the package `cz.petrexis.pallidium.plugin`) and slf4j, nothing else. The class loader isolates versions; it is **not a
sandbox**: a plug-in runs with the Server's rights, so the Server loads only JARs that Pallidium signed or that its owner confirmed.

## 1. The descriptor

```json
{
  "id": "example",
  "version": "1.0.0",
  "apiLevel": { "min": 1, "max": 1 },
  "mainClass": "org.example.ExamplePlugin",
  "publisher": "Example",
  "name": { "en": "Example", "cs": "Příklad" },
  "description": { "en": "Drives the example tool.", "cs": "Ovládá ukázkový nástroj." },
  "accepts": ["MAGNET", "TORRENT", "LINKS"],
  "capabilities": ["SELECT_FILES", "NEEDS_PROBE"]
}
```

| Member | Rule |
|---|---|
| `id` | `[a-z][a-z0-9-]{1,39}`; stays the same across versions |
| `version` | `major.minor.patch`, with an optional `-suffix` |
| `apiLevel` | the lowest and highest API level the plug-in works with |
| `accepts` | `LINKS` (http and https, also a link to a torrent), `MAGNET`, `TORRENT` (the file) |
| `capabilities` | `SELECT_FILES`, `EXTRACTS_ARCHIVES`, `NEEDS_PROBE` (see `Capability`) |

The JSON schema is in the API JAR (`PluginDescriptor.SCHEMA_RESOURCE`).

## 2. API level

`ApiLevel.CURRENT` rises with every change a plug-in or a host can see. A host supports a range of levels and loads a plug-in whose range shares one
with it. So: set `min` to the lowest level that has everything you use, and `max` to the level you built and tested with, raising it when you have
tested with a newer one. Within a major version new methods come as `default` methods, so an older plug-in keeps working.

## 3. The code

`mainClass` is a public class with a public constructor without parameters that implements `DownloadPlugin`:

* `settingFields()` - the form of an instance. Mark the field with the tool's URL with `SettingField.address`: the HTTP client reaches those addresses only.
* `create(settings, host)` - one `Downloader` per instance. No network access here; `check()` reports what is wrong.

A `Downloader` puts an input into the tool without downloading (`probe`, `poll`), downloads the chosen files (`start`, `status`) and takes the request
out again (`release` keeps the files, `cancel` may delete them). The rules are on the interface; the important ones:

* **Use the job tag** as the tool's tag, label or package name, so that you find the request after a restart and never touch another one.
* **A probe is repeatable.** The same job tag twice adds nothing.
* **Never change what you did not add.** If the tool already has the download, report `ALREADY_IN_TOOL`. A tool may drop a duplicate silently: check.
* **Never retry a failed login.** Tools ban the address.
* **No secrets or links** in messages and logs.
* A tool often acts on everything when told to start or stop. Start and stop your own request only; if the tool cannot do that, say so in the help of a setting.
* **Paths** you get (`ProbeRequest.folder`) and report (`CheckResult.downloadFolder`) are the tool's own; it may run in a container or on another machine.
  Paths of files are relative to the job folder.
* **Archives.** A tool that extracts by itself lists an archive as one file and never lists what it extracted; the Server reads the job folder. Report
  `EXTRACTING` until the tool is done writing. A tool may report a download as finished while it still extracts.
* **No file access.** The Server moves and deletes files. `HostServices.temporaryDirectory()` is for your own scratch data.

Use `HostServices.http()` for the tool and `HostServices.logger()` for messages. You cannot set the `Host` header; a tool that checks it must be told in
`check()` with `HOST_REFUSED`.

## 4. Build

Bundle what you need, but neither the API nor slf4j:

```groovy
plugins { id 'java' }

java.toolchain.languageVersion = JavaLanguageVersion.of(27)

repositories { mavenCentral(); mavenLocal() }

dependencies {
    compileOnly 'cz.petrexis.pallidium:pallidium-plugin-api:1.0.0-SNAPSHOT'

    testImplementation 'cz.petrexis.pallidium:pallidium-plugin-testkit:1.0.0-SNAPSHOT'
    testImplementation 'org.junit.jupiter:junit-jupiter:5.11.4'
    testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
}

tasks.named('jar') {
    from { configurations.runtimeClasspath.collect { it.isDirectory() ? it : zipTree(it) } }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    exclude 'META-INF/*.SF', 'META-INF/*.RSA', 'META-INF/*.DSA', 'module-info.class'
}

def checkPluginJar = tasks.register('checkPluginJar', JavaExec) {
    classpath = sourceSets.test.runtimeClasspath
    mainClass = 'cz.petrexis.pallidium.plugin.testkit.DescriptorCheck'
    args tasks.named('jar').get().archiveFile.get().asFile.absolutePath
    dependsOn 'jar'
}

tasks.named('check') { dependsOn checkPluginJar }

tasks.named('test') { useJUnitPlatform() }
```

## 5. Test

* **The contract:** extend `DownloaderContract` and return a `ToolHarness`, which creates your downloader and lets the test drive the tool behind it.
* **Without the tool:** `StubTool` is a local HTTP server that answers with what you recorded from the real one; `TestHost.forSettings` gives the host
  services with the same address limit as the Server.
* **With the tool:** point the same harness at a real one, for example in a container.
* **For a host:** `FakeDownloadPlugin` over a `FakeTool` is a download tool in memory that can write files, stall, ask for attention, refuse the login
  and forget requests.

`FakeContractTest` in this repository is a complete harness.

## 6. Signing

Pallidium's own plug-ins have a detached signature beside them, `<jar name>.sig`, and you do not need one:

```json
{ "keyId": "pallidium-plugins-1", "algorithm": "Ed25519", "signature": "<base64 over the exact bytes of the JAR>" }
```

A Server trusts Pallidium's keys only. Your JAR, signed or not, installs by upload after its owner confirms that they want a plug-in that is not from
Pallidium; the Server then runs only the very file they confirmed, and asks again at every update.
