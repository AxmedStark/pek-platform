# pek-platform

The code that all Pek Android apps share: the build setup, the design, the
internet code and the checks. [PekSeries](https://github.com/AxmedStark/PekSeries)
and [PekComics](https://github.com/AxmedStark/PekComics) use it. Nothing in here
may know what a single app is about.

| Folder | What it holds |
|---|---|
| `modules/common` | `PekResult`, `DataError` and the online check. Plain Kotlin |
| `modules/auth` | Signs the user in with Google through Firebase, confirms and deletes the account. Without it, an app has no accounts |
| `modules/files` | Reads zips that anybody could have made, sorts file names as a person does, and says why a file cannot be opened. Plain Kotlin |
| `modules/network` | The HTTP client with cache, time limit and retry, and the translation of exceptions into `DataError` |
| `modules/notifications` | Shows the pushes of Firebase, and keeps the phone subscribed to the topics of what the user follows |
| `modules/other-apps` | Copies a file that another app gives, and asks for its name. Lists the files in a folder that the user chose. The other app may crash, lie or never stop sending |
| `modules/pdf` | Draws the pages of a PDF in a process without any rights, because anybody could have made the file. Other kinds of files can use the same kind of process |
| `modules/devtools` | Chucker and the log of every request. Only for a build for development |
| `modules/ui` | The theme, buttons, cards, loading and error views, a page to zoom, and more, with picture tests |
| `modules/testing` | The test libraries and small test tools |
| `build-logic` | The Gradle plugins `pek.*`, which hold everything the module build files have in common |
| `gradle/libs.versions.toml` | The one list of library versions |
| `config`, `.github/actions` | The detekt rules, and the steps that prepare a check on GitHub |

In an app the modules are called `:platform:common`, `:platform:network` and so on.

## Use it in an app

The app links to one commit of this repo, as a git submodule in the folder
`pek-platform`, and builds the code together with its own.

```bash
git submodule add https://github.com/AxmedStark/pek-platform.git pek-platform
```

In the app's `settings.gradle.kts`:

```kotlin
pluginManagement {
    includeBuild("pek-platform/build-logic")
    // repositories as in the settings.gradle.kts of this repo
}

dependencyResolutionManagement {
    // repositories as in the settings.gradle.kts of this repo
    versionCatalogs {
        create("libs") {
            from(files("pek-platform/gradle/libs.versions.toml"))
        }
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

apply(from = "pek-platform/modules.settings.gradle.kts")
```

The app's root `build.gradle.kts` applies `alias(libs.plugins.pek.checks)`, and
its `gradle.properties` says with `pek.minimumCoverage` how many percent of the
lines its tests must cover. Take the other settings from the `gradle.properties`
of this repo, and copy its `.editorconfig`. Two more files are optional: known
detekt findings in `config/detekt/baseline.xml`, and classes that never change in
`config/compose/stability.conf`.

Chucker and the request log come with one line in the app module. Only that build
gets them, and it needs nothing else:

```kotlin
"devDebugImplementation"(projects.platform.devtools)
```

An app with accounts adds `projects.platform.auth`. It needs a Firebase project,
and says with Hilt under which id Google knows it:

```kotlin
@Provides
@GoogleClientId
fun provideGoogleClientId(@ApplicationContext context: Context): String =
    context.getString(R.string.default_web_client_id)
```

An app with notifications adds `projects.platform.notifications`. It provides with
Hilt a `PushReader`, a `NotificationLook` and a `TopicSynchronizer`. Its Application
calls `TopicSyncScheduler.start()` and gives WorkManager the `TopicWorkerFactory`.
Without that WorkManager crashes, because the module turns its own start off:

```kotlin
override val workManagerConfiguration: Configuration
    get() = Configuration.Builder().setWorkerFactory(workerFactory).build()
```

With `projects.platform.pdf` the Application of an app also starts in a process
without internet, permissions or the app's files. What it does at the start must
not need any of them.

On GitHub, check the app out with `submodules: true`, then use
`./pek-platform/.github/actions/setup-build`. An app with Firebase also keeps a
placeholder config at `.github/ci/firebase-placeholder.json`.

After cloning an app for the first time, and after pulling a newer link:

```bash
git submodule update --init
```

## Change something

1. Change it here, in a pull request. `main` is protected and needs green checks.
2. Within a week every app gets a pull request from Dependabot that moves its link to the new commit. The app's own checks show if anything breaks.

To have it in an app sooner, run this there and open the pull request yourself:

```bash
git submodule update --remote pek-platform
```

An app stays on its commit until its own pull request is merged, so a change here
never breaks an app by itself.

| Change here | In each app |
|---|---|
| A fix, or something new | Only the pull request with the new link |
| Something renamed or removed | The new link plus the matching code change |
| A library update | Only the pull request with the new link |

Branches are called `fix/`, `feature/` or `chore/` plus the topic. Commits and pull
requests are titled `[x.y.z] what changes`, and every one adds an entry to
[CHANGELOG.md](CHANGELOG.md).

## Commands

They need JDK 17 and the Android SDK, but no app and no keys.

```bash
./gradlew assemble lint test                  # build and test everything
./gradlew spotlessCheck detekt                # code format and code checks
./gradlew spotlessApply                       # format the code, rules in .editorconfig
./gradlew :koverLogCoverage                   # test coverage
./gradlew :platform:ui:recordRoborazziDebug   # save new pictures of the shared parts
./gradlew :platform:pdf:connectedDebugAndroidTest  # real PDF files, needs an emulator or a phone
```

The tests of `modules/ui` draw the shared parts and compare them with the pictures
in `src/test/pictures`. If one fails, the old and new look are side by side in
`modules/ui/build/outputs/roborazzi`.

## License

All rights reserved. The code is public to read, not to reuse: see [LICENSE](LICENSE).
