<a id="readme-top"></a>

<!-- PROJECT SHIELDS -->
[![Contributors][contributors-shield]][contributors-url]
[![Forks][forks-shield]][forks-url]
[![Stargazers][stars-shield]][stars-url]
[![Issues][issues-shield]][issues-url]
[![Apache-2.0 License][license-shield]][license-url]

<!-- PROJECT LOGO -->
<br />
<div align="center">
  <a href="https://github.com/petrexis/pallidium-plugin-api">
    <img src="assets/icon.png" alt="Logo" width="80" height="80">
  </a>

  <h3 align="center">pallidium-plugin-api</h3>

  <p align="center">
    The plug-in interface and test kit for download tools of the Pallidium Server
    <br />
    <br />
    <a href="GUIDE.md"><strong>How to write a plug-in »</strong></a>
    <br />
    <br />
    <a href="#usage">View Usage</a>
    &middot;
    <a href="https://github.com/petrexis/pallidium-plugin-api/issues/new?labels=bug">Report Bug</a>
    &middot;
    <a href="https://github.com/petrexis/pallidium-plugin-api/issues/new?labels=enhancement">Request Feature</a>
  </p>
</div>

<!-- TABLE OF CONTENTS -->
<details>
  <summary>Table of Contents</summary>
  <ol>
    <li>
      <a href="#about-the-project">About The Project</a>
      <ul>
        <li><a href="#built-with">Built With</a></li>
      </ul>
    </li>
    <li>
      <a href="#getting-started">Getting Started</a>
      <ul>
        <li><a href="#prerequisites">Prerequisites</a></li>
        <li><a href="#installation">Installation</a></li>
      </ul>
    </li>
    <li><a href="#usage">Usage</a></li>
    <li><a href="#roadmap">Roadmap</a></li>
    <li><a href="#contributing">Contributing</a></li>
    <li><a href="#license">License</a></li>
    <li><a href="#contact">Contact</a></li>
    <li><a href="#acknowledgments">Acknowledgments</a></li>
  </ol>
</details>

## About The Project

The Java interfaces a **download-tool plug-in** of the [Pallidium](https://github.com/petrexis/pallidium) Server implements, and a test kit to build one against. A plug-in only talks to its tool (a BitTorrent client, a download manager); the Server does every file operation.

Here's why:
* A small surface: the API uses only JDK and slf4j types
* A test kit with contract tests, a fake tool, a test host, a stub HTTP server and a package check, so a plug-in can be built and tested without its tool
* An explicit **API level (now 1)**, so a Server knows which plug-ins it can load
* Apache-2.0, and a plug-in written against this API may have any licence

| Module | Coordinates | What it is |
|---|---|---|
| `pallidium-plugin-api` | `cz.petrexis.pallidium:pallidium-plugin-api:<version>` | The interfaces and the package descriptor |
| `pallidium-plugin-testkit` | `cz.petrexis.pallidium:pallidium-plugin-testkit:<version>` | Fake tool, contract tests, test host, stub HTTP server, package check |

<p align="right">(<a href="#readme-top">back to top</a>)</p>

### Built With

* [![Java][Java.com]][Java-url] 27
* [![Gradle][Gradle.org]][Gradle-url]
* [slf4j](https://www.slf4j.org/)
* [JUnit 5](https://junit.org/junit5/) - the test kit

<p align="right">(<a href="#readme-top">back to top</a>)</p>

## Getting Started

### Prerequisites

* JDK 27

<p align="right">(<a href="#readme-top">back to top</a>)</p>

### Installation

`<version>` is a [release](https://github.com/petrexis/pallidium-plugin-api/releases) of this repository (the first is `1.0.0`), or `1.0.0-SNAPSHOT` for an unreleased checkout. There are three ways to use it:

* **Composite build:** clone next to your project and add `includeBuild('../pallidium-plugin-api')` to its `settings.gradle`; the coordinates above then resolve to the checkout.
* **Local Maven, no account needed:** check out the tag `v<version>`, run `SYS_VERSION=<version> ./gradlew publishToMavenLocal`, then add `mavenLocal()` to your repositories.
* **GitHub Packages:** `https://maven.pkg.github.com/petrexis/pallidium-plugin-api`. GitHub asks for a token with `read:packages` even for public packages.

To build and test this repository:

```sh
./gradlew test
```

<p align="right">(<a href="#readme-top">back to top</a>)</p>

## Usage

**[How to write a plug-in](GUIDE.md)** covers the package descriptor, the API level, the rules of a `Downloader`, the build and the tests.

The smallest plug-in the package check accepts ([`SamplePlugin`](pallidium-plugin-testkit/src/test/java/sample/SamplePlugin.java)):

```java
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
```

To check a real `Downloader` against the contract, extend `DownloaderContract`; [`FakeContractTest`](pallidium-plugin-testkit/src/test/java/cz/petrexis/pallidium/plugin/testkit/FakeContractTest.java) is a complete example.

<p align="right">(<a href="#readme-top">back to top</a>)</p>

## Roadmap

See the [open issues](https://github.com/petrexis/pallidium-plugin-api/issues) for a full list of proposed features (and known issues).

<p align="right">(<a href="#readme-top">back to top</a>)</p>

## Contributing

If you have a suggestion that would make this better, please fork the repo and create a pull request. You can also simply open an issue with the tag "enhancement".

1. Fork the Project
2. Create your Feature Branch (`git checkout -b feature/AmazingFeature`)
3. Commit your Changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the Branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

<p align="right">(<a href="#readme-top">back to top</a>)</p>

## License

Apache-2.0, see [LICENSE](LICENSE). A plug-in written against this API may have any licence.

<p align="right">(<a href="#readme-top">back to top</a>)</p>

## Contact

Petr Bednář - [@pPetrBednar](https://github.com/pPetrBednar)

Project Link: [https://github.com/petrexis/pallidium-plugin-api](https://github.com/petrexis/pallidium-plugin-api)

<p align="right">(<a href="#readme-top">back to top</a>)</p>

## Acknowledgments

* [Pallidium](https://github.com/petrexis/pallidium) - the product these plug-ins extend
* [Img Shields](https://shields.io)
* [Best-README-Template](https://github.com/othneildrew/Best-README-Template) - this README's structure

<p align="right">(<a href="#readme-top">back to top</a>)</p>


<!-- MARKDOWN LINKS & IMAGES -->
[contributors-shield]: https://img.shields.io/github/contributors/petrexis/pallidium-plugin-api.svg?style=for-the-badge
[contributors-url]: https://github.com/petrexis/pallidium-plugin-api/graphs/contributors
[forks-shield]: https://img.shields.io/github/forks/petrexis/pallidium-plugin-api.svg?style=for-the-badge
[forks-url]: https://github.com/petrexis/pallidium-plugin-api/network/members
[stars-shield]: https://img.shields.io/github/stars/petrexis/pallidium-plugin-api.svg?style=for-the-badge
[stars-url]: https://github.com/petrexis/pallidium-plugin-api/stargazers
[issues-shield]: https://img.shields.io/github/issues/petrexis/pallidium-plugin-api.svg?style=for-the-badge
[issues-url]: https://github.com/petrexis/pallidium-plugin-api/issues
[license-shield]: https://img.shields.io/badge/license-Apache--2.0-blue.svg?style=for-the-badge
[license-url]: LICENSE
[Java.com]: https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white
[Java-url]: https://www.java.com/
[Gradle.org]: https://img.shields.io/badge/Gradle-02303A?style=for-the-badge&logo=gradle&logoColor=white
[Gradle-url]: https://gradle.org/
