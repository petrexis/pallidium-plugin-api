# Pallidium plug-in API

The Java interfaces a **download-tool plug-in** of the Pallidium Server implements, and a test kit to build one against. A plug-in only talks to its tool
(a BitTorrent client, a download manager); the Server does every file operation.

| Module | Coordinates | What it is |
|---|---|---|
| `pallidium-plugin-api` | `cz.petrexis.pallidium:pallidium-plugin-api:1.0.0-SNAPSHOT` | The interfaces and the package descriptor. JDK and slf4j types only |
| `pallidium-plugin-testkit` | `cz.petrexis.pallidium:pallidium-plugin-testkit:1.0.0-SNAPSHOT` | Fake tool, contract tests, test host, stub HTTP server, package check |

**API level: 1.** Java 27.

[How to write a plug-in](GUIDE.md).

## Use it

Three ways; `<version>` is a release of this repository (`1.0.0-SNAPSHOT` for an unreleased checkout):

* Composite build: clone next to your project and add `includeBuild('../pallidium-plugin-api')` to its `settings.gradle`; the coordinates above then resolve to the checkout.
* Local Maven, no account needed: check out the tag `v<version>`, run `SYS_VERSION=<version> ./gradlew publishToMavenLocal`, then add `mavenLocal()` to your repositories.
* GitHub Packages: `https://maven.pkg.github.com/petrexis/pallidium-plugin-api`. GitHub asks for a token with `read:packages` even for public packages.

## Build

    ./gradlew test

## Licence

Apache-2.0, see [LICENSE](LICENSE). A plug-in written against this API may have any licence.
