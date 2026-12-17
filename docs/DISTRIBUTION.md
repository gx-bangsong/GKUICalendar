# Distribution identities

GKUICalendar has two Gradle install identities from one source tree. `legacy` is the default and remains the identity used by LineageOS/Soong. `standalone` is a separate install that can coexist with the system build.

| Distribution | Release application ID | Debug application ID |
| --- | --- | --- |
| `legacy` (default) | `org.lineageos.etar` | `org.lineageos.etar.debug` |
| `standalone` | `io.github.gxbangsong.gkuicalendar` | `io.github.gxbangsong.gkuicalendar.debug` |

The source namespace stays `ws.xsoh.etar`; Java/Kotlin package names and generated `R`/`BuildConfig` packages do not change. Only the installed application ID changes.

## Build

```sh
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew -Pdistribution=standalone assembleDebug
./gradlew -Pdistribution=standalone assembleRelease
```

The `distribution` property accepts only `legacy` or `standalone`; an unknown value fails Gradle configuration. The standalone APK is written to the normal Gradle APK output path, so copy it before building another distribution if both artifacts need to be retained. GitHub Actions preserves them as separately named artifacts.

`app:generateBp` is for the legacy identity only. Do not pass `-Pdistribution=standalone` when generating Soong files. The standalone target is Gradle-only and does not alter `app/Android.bp` or the LineageOS package. The release workflow publishes both signed APKs under distinct filenames and includes a separate `build-info-standalone.json`; `build-info.json` remains the legacy metadata file used by GKUI-Pack.

## Runtime behavior

- Both identities use the same calendar features and Android Calendar Provider. Calendar data remains in the system provider and is not duplicated by the app package.
- Android keeps each application's private preferences and private files separate. A standalone install therefore has its own settings and private app data.
- Search suggestions and launcher shortcuts use the selected application ID through Gradle-provided resources; no static authority or shortcut package is shared between the identities.
- Debug builds append `.debug` to the selected identity. The legacy release identity and AOSP update path remain unchanged.

## Verification

`.github/workflows/android-ui-tests.yml` runs the agenda UI tests for both distributions on an API 35 emulator and checks each debug APK's application ID with `apkanalyzer`.
