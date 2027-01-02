# Changelog

All notable changes to `pek-platform` will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html):
the first number changes when an app has to change its code.

## [1.0.18] - 2027-01-02
### Added
- **Who Is Signed In:** `AuthRepository.account` gives the name, email and photo of the signed-in user, for a profile page. `UserPhoto` can also be shown without a tap.

## [1.0.17] - 2027-01-01
### Added
- **Pages to Zoom:** `:platform:ui` has the zoom of the PekComics reader. Two fingers or a double tap zoom in, and at the edge of the page a swipe turns to the next one. `HideSystemBars` hides the clock and the buttons of the phone while the user reads. PekBooks needs both for PDF files.

## [1.0.16] - 2027-01-01
### Added
- **PDF Files:** The new module `:platform:pdf` draws the pages of a PDF. It comes from PekComics, and PekBooks needs the same. Android's code for PDF files runs in a process without any rights, so a harmful file cannot reach the app. The app can use the same kind of process for other files, as PekComics does for RAR.

## [1.0.15] - 2027-01-01
### Added
- **Folder of the User:** `ChosenFolder` in `:platform:other-apps` keeps the one folder that the user chose and lists the files in it, also in the folders inside. It comes from PekComics, and PekBooks needs the same. A broken folder inside does not hide the others. A file that is in two folders is listed once.

## [1.0.14] - 2026-12-31
### Added
- **Notifications:** The new module `:platform:notifications` shows the pushes of Firebase and opens the right screen after a tap. It keeps the phone subscribed to what the user follows, and tries again until that works. It comes from PekSeries, and PekComics needs the same for new issues.
- **Accounts for Tests:** `:platform:testing` has a `FakeAuthRepository` and a `FakeTopicSynchronizer`.

## [1.0.13] - 2026-12-31
### Added
- **Sign-in with Google:** The new module `:platform:auth` lets the user choose a Google account, signs them in through Firebase, and confirms and deletes the account. It comes from PekSeries, and PekComics needs the same to follow a series. An app that wants to count sign-ins does it itself.

## [1.0.12] - 2026-12-31
### Added
- **Files of Other Apps:** The new module `:platform:other-apps` copies a file that another app gives and asks for its name. It comes from PekComics, and PekBooks needs the same. A file that never ends is cut off, and a crash of the other app does not reach ours.

## [1.0.11] - 2026-12-31
### Added
- **Readium:** The list of libraries has `readium`, which shows EPUB books, and `jsoup`, which cleans their pages. PekBooks needs both.
- **Newer Java on Old Android:** The Gradle plugin `pek.android.desugaring` turns it on for one module. Readium asks for it.

## [1.0.10] - 2026-12-31
### Added
- **Files of the User:** The new module `:platform:files` reads zips without trusting them, sorts names so that 10 comes after 9, and turns each problem into a `DataError.File`. It comes from PekComics, and PekBooks needs the same for EPUB books. File names in every alphabet are read right.
- **Zips for Tests:** `:platform:testing` makes zips, also broken ones.

## [1.0.9] - 2026-12-27
### Changed
- **License:** All rights reserved instead of Apache 2.0. The code stays public to read, but may not be reused without permission. Versions up to 1.0.8 stay under Apache 2.0.

## [1.0.8] - 2026-12-27
### Changed
- **Test Tools in Their Own Module:** Chucker and the log of all requests move from `:platform:network` to the new `:platform:devtools`. Before, every debug build had them, also `prodDebug`. Now an app chooses the builds that get them.

## [1.0.7] - 2026-12-27
### Changed
- **Android 37.2:** The apps are built with the Android SDK 37.2 instead of 37.1. The library for CBR files asks for it. Which phones can install the apps, and how Android treats them, stays the same.

## [1.0.6] - 2026-12-27
### Added
- **CBR Files:** The list of libraries has `libarchive`, which reads RAR files. PekComics needs it for comics in the CBR format.
- **Tests on a Device:** The list has `androidx-test-runner`, so an app can test what only works on a real Android.

## [1.0.5] - 2026-12-27
### Added
- **Coil without Compose:** The list of libraries has `coil` next to `coil-compose`, in the same version. A module that only loads pictures no longer has to take the screen code with it.

## [1.0.4] - 2026-12-27
### Changed
- **PekComics in the README:** The README names PekComics as the second app that uses this code.

## [1.0.3] - 2026-12-27
### Added
- **File Errors:** `DataError` knows what can be wrong with a file of the user: gone, damaged, locked with a password, empty, too large or not supported. Each one has its own message.

## [1.0.2] - 2026-12-27
### Fixed
- **Apps without Firebase:** The GitHub checks prepare the build of an app that has no Firebase. Before, they stopped at the missing placeholder config.

## [1.0.1] - 2026-12-27
### Changed
- **New Name of PekSeries:** The README links to the PekSeries repository under its new, shorter name.

## [1.0.0] - 2026-12-27
### Added
- **Own Repository:** The shared code of the Pek apps moves out of the PekSeries repository, with its history. The commits before this one carry the version numbers of PekSeries.
- **Works Alone:** The repo builds, tests and checks itself without an app, on GitHub too.

### Changed
- **Modules in One Folder:** The shared modules move to `modules`. Their names, such as `:platform:ui`, stay the same.
- **Optional List:** An app without `config/compose/stability.conf`, the list of classes that never change, no longer gets a warning about it.

### Fixed
- **Permissions Included:** `:platform:network` declares the permissions for the internet and the online check itself. An app that forgot them would have crashed.
