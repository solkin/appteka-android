## <img src="app/src/main/ic_launcher-web.png" alt="" width="48" height="48" align="absmiddle"> Appteka

Android client for [Appteka](https://appteka.store), an open marketplace for Android apps from indie developers and the community.

<p>
  <a href="https://appteka.store"><img src="https://img.shields.io/badge/dynamic/json?color=32A304&label=Appteka&query=%24.newer.ver_name&url=https%3A%2F%2Fappteka.store%2Fapi%2F1%2Fupdate%3Fbuild%3D1" alt="Appteka" height="20"></a>
  <a href="https://apt.izzysoft.de/packages/com.tomclaw.appsend"><img src="https://img.shields.io/endpoint?url=https://apt.izzysoft.de/fdroid/api/v1/shield/com.tomclaw.appsend&label=IzzyOnDroid" alt="IzzyOnDroid" height="20"></a>
  <a href="LICENSE.txt"><img src="https://img.shields.io/badge/License-GPLv3-blue.svg" alt="License: GPLv3" height="20"></a>
</p>

<p>
  <img src="art/main.jpg" alt="Store" width="200">
  <img src="art/app.jpg" alt="App details" width="200">
  <img src="art/profile.jpg" alt="Profile" width="200">
  <img src="art/topics.jpg" alt="Discussions" width="200">
</p>

### Download

Available on [appteka.store](https://appteka.store), [IzzyOnDroid](https://apt.izzysoft.de/packages/com.tomclaw.appsend), and [GitHub Releases](https://github.com/solkin/appteka-android/releases). Requires Android 6.0+ (API 23).

### Features

- Browse, search, and install Android apps from the Appteka catalog.
- Upload and publish your own APKs directly from the device.
- Extract and back up APKs from installed apps, including system apps.
- Rate apps, write reviews, follow publishers, and discuss apps in real-time chat.
- Manage favorites, downloads, and installed apps.

### Security & Legal

Uploaded APKs go through automated signature and static security checks along with content moderation. Appteka is an open user-generated platform, so automated checks cannot guarantee every file is safe. Review the publisher, ratings, and feedback before installing.

[Terms of Service](https://appteka.store/legal) · [DMCA](https://appteka.store/dmca) · [Contacts & Donations](https://appteka.store/contacts)

### Building

Requires JDK 17 and Android SDK 37.

```bash
./gradlew assembleDebug
```

For a signed release build, provide `storeFile` (relative to the repo root), `storePassword`, `keyAlias`, and `keyPassword` via `gradle.properties` or `-P` flags:

```bash
./gradlew assembleRelease
```

Built APKs are placed in `app/build/outputs/apk/<buildType>/appteka-<versionName>-<versionCode>.apk`.

### Codebase

- **Stack:** Kotlin, AndroidX, Material 3, Dagger 2 (KSP), RxJava 3, Retrofit 3, OkHttp 5, [Simple Image Loader](https://github.com/solkin/simple-image-loader).
- **Modules:** `:app` (main application) and `:krop` (image cropper).
- **Layout:** screens live under `app/src/main/java/com/tomclaw/appsend/screen/` with an MVP split (Activity/Fragment, Presenter, View, Interactor, Converter). Shared layers live alongside in `core/`, `di/`, `download/`, `install/`, `upload/`, and `util/`.

### Contributing

Report bugs or request features in [Issues](https://github.com/solkin/appteka-android/issues), or open a pull request. Translations live in `app/src/main/res/values-*/strings.xml`.

### License

Licensed under [GNU GPL v3.0 or later](LICENSE.txt).
