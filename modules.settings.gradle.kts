// The shared modules. Every app applies this file in its settings.gradle.kts, so
// a new shared module is added here once.
include(":platform:common")
include(":platform:network")
include(":platform:testing")
include(":platform:ui")

val platformDir = rootDir.resolve("pek-platform")
project(":platform").projectDir = platformDir
project(":platform").children.forEach { it.projectDir = platformDir.resolve(it.name) }
