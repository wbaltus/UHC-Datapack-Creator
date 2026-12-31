plugins {
    // Downloads JDK 25 when it is not installed.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "uhc"

include("uhc-core", "uhc-plugin", "uhc-tools")
