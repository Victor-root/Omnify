# Building Omnify

How to build Omnify yourself, from the exact code of a published version.

## What you need

- **Git**
- **Android Studio**, for the Android SDK and the Java that starts the build. The exact Java version the project uses is downloaded on its own.
- About 6 GB of free memory, and a few gigabytes of disk.

## 1. Get the code

```bash
git clone https://github.com/Victor-root/Omnify.git
cd Omnify
git checkout 1.0.10-beta.11
```

The last line picks a published version. Replace the number with the one you want from the [releases page](https://github.com/Victor-root/Omnify/releases), or skip that line to build the latest code.

## 2. Create your signing key (once)

Android only installs signed apps, and the project's key is private, so your build needs a key of your own:

```bash
keytool -genkeypair -keystore my-key.jks -alias omnify -keyalg RSA -keysize 4096 -validity 10000
```

`keytool` comes with Java. Android Studio can also create the key, under **Build** → **Generate Signed App Bundle / APK**.

Then create a `keystore.properties` file at the root of the project:

```properties
storeFile=my-key.jks
storePassword=your password
keyAlias=omnify
keyPassword=your password
```

Git ignores both files. Keep them safe: you need the same key to update your own build later.

## 3. Build

Published versions are betas for now, so this builds the same variant:

```bash
./gradlew assembleBeta
```

On Windows, write `gradlew.bat` instead of `./gradlew`. The APK lands in `app/build/outputs/apk/beta/`, named after its version, for instance `Omnify-v1.0.10-beta.11.apk`.

| Command | What you get |
|---|---|
| `assembleBeta` | What the releases page publishes today. |
| `assembleRelease` | The stable variant. None is published yet. |
| `assembleDebug` | For testing a change: extra logs, and no key needed. |

## 4. Install

Copy the APK to your phone and open it, or plug the phone in with USB debugging on and run:

```bash
./gradlew installBeta
```

**Your build can't replace the official one**, and the other way around: they aren't signed with the same key. Export your data first (**Settings** → **Backup and restore**), uninstall the official version, then install yours. From then on, build your updates yourself too.

## If it goes wrong

- **`JAVA_HOME is not set`**: point it to the `jbr` folder inside Android Studio's own folder.
- **`SDK location not found`**: open the project once in Android Studio, or create a `local.properties` file with `sdk.dir=/path/to/your/android/sdk`.
- **It fails after pulling changes**: run `./gradlew clean --refresh-dependencies` and build again.
- **Out of memory**: lower `-Xmx6g` in `gradle.properties`.
- **No `installBeta` task**: the build found no `keystore.properties`, see step 2.

---

Only want to check that an APK is the official one? Compare its certificate with the [fingerprint in the README](../README.md#-download).

*To contribute, see [CONTRIBUTING.md](../CONTRIBUTING.md).*
