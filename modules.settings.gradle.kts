// The shared modules. Every app applies this file in its settings.gradle.kts, so
// a new shared module is added here once.
include(":platform:auth")
include(":platform:common")
include(":platform:devtools")
include(":platform:files")
include(":platform:network")
include(":platform:notifications")
include(":platform:other-apps")
include(":platform:pdf")
include(":platform:testing")
include(":platform:ui")

// Next to this file, wherever that is: a folder inside an app, or this repo alone.
val modulesDir = buildscript.sourceFile!!.resolveSibling("modules")
project(":platform").projectDir = modulesDir
project(":platform").children.forEach { it.projectDir = modulesDir.resolve(it.name) }
