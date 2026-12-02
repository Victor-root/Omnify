<div align="center">

**A clutter-free F-Droid client that also installs apps from anywhere.**

[![Latest release](https://img.shields.io/github/v/release/Victor-root/Omnify?style=for-the-badge&logo=github&label=release&include_prereleases)](https://github.com/Victor-root/Omnify/releases/latest)
[![Last update](https://img.shields.io/github/last-commit/Victor-root/Omnify/main?style=for-the-badge&logo=git&label=last%20update)](https://github.com/Victor-root/Omnify/commits/main)
[![Downloads](https://img.shields.io/github/downloads/Victor-root/Omnify/total?style=for-the-badge&logo=github&label=downloads)](https://github.com/Victor-root/Omnify/releases)

[![Android](https://img.shields.io/badge/Android-6.0%2B%20%C2%B7%20TV-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Victor-root/Omnify#-highlights)
[![F-Droid repositories](https://img.shields.io/badge/F--Droid-repositories-1976D2?style=for-the-badge&logo=fdroid&logoColor=white)](https://github.com/Victor-root/Omnify#-highlights)

[![External sources](https://img.shields.io/badge/External%20sources-GitHub%20%C2%B7%20GitLab%20%C2%B7%20Codeberg%20%C2%B7%20Forgejo-8A2BE2?style=for-the-badge&logo=git&logoColor=white)](https://github.com/Victor-root/Omnify#-highlights)
[![Automatic updates](https://img.shields.io/badge/External%20apps-auto--updated-2ea44f?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Victor-root/Omnify#-highlights)

<a href="https://victor-root.github.io/Omnify/"><picture><source media="(prefers-color-scheme: dark)" srcset=".github/assets/website-dark.webp"><img width="820" alt="The Omnify website: the full feature list with real screenshots, the download link, and the tools to share a repository or badge a project" src=".github/assets/website-light.webp" /></picture></a>

**[victor-root.github.io/Omnify](https://victor-root.github.io/Omnify/)** has the full
feature list with real screenshots, the download link, and the tools to share a
private repository by link or badge your own project. Thirteen languages, light and dark.

</div>

> [!WARNING]
> **Free and Open-Source Android is under threat.**
> Google plans to make Android more locked-down, restricting your freedom to install the apps of your choice.
> Make your voice heard: [**Keep Android Open**](https://keepandroidopen.org/).

---

## 📸 Screenshots

<p align="center">
<picture><source media="(prefers-color-scheme: dark)" srcset="website/assets/screenshots/explore-dark.webp"><img width="200" alt="The Explore home screen" src="website/assets/screenshots/explore-light.webp" /></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset="website/assets/screenshots/external-dark.webp"><img width="200" alt="The External tab, showing tracked sources" src="website/assets/screenshots/external-light.webp" /></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset="website/assets/screenshots/addsource-dark.webp"><img width="200" alt="Adding a source: a repository, one app, or a whole account" src="website/assets/screenshots/addsource-light.webp" /></picture>
</p>
<p align="center">
<picture><source media="(prefers-color-scheme: dark)" srcset="website/assets/screenshots/adaway-dark.webp"><img width="200" alt="AdAway's page, with its README" src="website/assets/screenshots/adaway-light.webp" /></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset="website/assets/screenshots/glasskeep-dark.webp"><img width="200" alt="GlassKeep's page, with its README" src="website/assets/screenshots/glasskeep-light.webp" /></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset="website/assets/screenshots/shizuku-dark.webp"><img width="200" alt="Shizuku's page, with its README" src="website/assets/screenshots/shizuku-light.webp" /></picture>
</p>
<p align="center">
<picture><source media="(prefers-color-scheme: dark)" srcset="website/assets/screenshots/tv-green-dark.webp"><img width="720" alt="Omnify on Android TV" src="website/assets/screenshots/tv-green.webp" /></picture>
</p>

---

## ✨ Highlights

- **Install apps from anywhere**: follow a project's releases on **GitHub, GitLab, Codeberg or a self-hosted Gitea/Forgejo/GitLab**, one app or a whole account at once, with no F-Droid repository needed. Omnify picks the right APK for your phone, shows the real name and icon before installing, and keeps the app up to date like any other.
- **Every F-Droid repository** you want, synced in the background, with a clear Explore home (new, recently updated, most downloaded, categories).
- **Made for Android TV**: a real remote-friendly interface, "Made for TV" detection, and a pack of free TV apps ready to install.
- **Material You**, rebuilt in Jetpack Compose: pick an accent color, follow your wallpaper, or let each app's page take its own icon's color.
- **Silent installs and updates** with root, Shizuku or Sui, or Android's own installer.
- **Built-in translation** of app descriptions: online, self-hosted, or fully offline on your device.
- **Hide the apps** you don't care about, and **back up** your repositories, sources and settings in one file.

Maintain a project? A **Get it on Omnify** badge in your README lets anyone follow your releases in one tap. Get yours on [the badge page](https://victor-root.github.io/Omnify/add).

[![Get it on Omnify](website/assets/get-it-on-omnify.svg)](https://victor-root.github.io/Omnify/add)

---

## 🛡️ Security & privacy

- The signing certificate is **checked before every install**, and you can view and copy it on the app's page.
- Anti-features, permissions, and apps that need **Google services** (and how well **microG** covers them) are flagged clearly.
- The optional GitHub token needs **no permission at all**: it only lifts GitHub's rate limit.

---

## 🧪 Why a beta?

The core is solid and I use Omnify every day, but it is still a beta. External sources deserve the most attention: every project publishes its releases its own way, and Omnify has to work it out without an index to guide it. If a name, an icon, a version or a badge looks wrong on a source you added, please say so: even a simple "this looks wrong" helps make the next one right. See the [Contributing Guide](CONTRIBUTING.md).

---

## 📥 Download

Get the latest APK from [**GitHub Releases**](https://github.com/Victor-root/Omnify/releases/latest), or build it yourself with the [Building Guide](docs/building.md). Requires Android 6.0 or newer.

Every release is signed with the same certificate. Its SHA-256 fingerprint (check it with `apksigner verify --print-certs`):

```
F2:2B:D7:B4:63:D8:D8:9C:A1:AC:3B:6C:41:DB:0B:25:AA:C7:7B:86:24:C9:70:E4:52:81:2D:32:19:42:A9:71
```

---

## 🗣️ Languages

Fully translated in **English, French, German, Russian, Chinese (Simplified), Polish, Portuguese (Brazil), Spanish, Indonesian, Turkish, Italian, Dutch and Japanese**. The other languages inherited from Droid-ify miss everything added since. Reviews and new languages are welcome, see the [Contributing Guide](CONTRIBUTING.md).

---

## 🔀 Why this fork?

I use Droid-ify every day, and I wanted fixes and features that mattered for that daily use. Many of them were built with AI assistance, and [Droid-ify](https://github.com/Droid-ify/client) has chosen to stay AI-free, which is entirely their call. Forking was the only way to keep improving the app at my own pace.

**This is not a fork against Droid-ify.** I have deep respect for the project and its author, and Omnify only exists because Droid-ify gave it such a strong foundation. Thanks also to **[Foxy-Droid](https://github.com/kitsunyan/foxy-droid)** by **kitsunyan**, the client Droid-ify grew from.

---

## 💜 Support

Omnify is free, and will stay that way. I build it in my spare time, because I love open source and want an app store I can trust.

The simplest way to help costs nothing: **⭐ star the repository**. It helps other people find Omnify, and it shows me the project is worth the time I put into it. A bug report or a translation helps a lot too.

And if you feel like giving something back, you can, entirely optional:

- **Bitcoin (BTC)**: `bc1q0juq85jc0ja56uw6y3vgr027czsw26cam926tn`
- **Monero (XMR)**: `8BwqFRk7ofSLkYq2gtRyWEBQit86C58M6SebpEL7kP5R2vWPsAUGobGDMfR3aKA1jHJ5Qp8qbYyNLZLFv9z6YBdaKixGyPt`

---

## 📄 License

```
Omnify, a fork of Droid-ify

Copyright (C) 2025 LooKeR (original Droid-ify)
Copyright (C) 2026 Victor-root (Omnify fork)

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program. If not, see <http://www.gnu.org/licenses/>.
```
