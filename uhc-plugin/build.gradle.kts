plugins {
    id("xyz.jpenilla.run-paper") version "3.2.0"
}

val minecraftVersion = "26.3"
val paperBuild = "278"

dependencies {
    implementation(project(":uhc-core"))
    compileOnly("io.papermc.paper:paper-api:$minecraftVersion.build.$paperBuild-stable")

    testImplementation("io.papermc.paper:paper-api:$minecraftVersion.build.$paperBuild-stable")
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v26.3:4.134.1")
}

// MockBukkit skips a test if it does not support something, so the build would succeed without testing anything.
tasks.test {
    addTestListener(object : TestListener {
        override fun beforeSuite(suite: TestDescriptor) {}
        override fun beforeTest(test: TestDescriptor) {}
        override fun afterTest(test: TestDescriptor, result: TestResult) {}
        override fun afterSuite(suite: TestDescriptor, result: TestResult) {
            if (suite.parent == null && result.skippedTestCount > 0) {
                throw GradleException("${result.skippedTestCount} tests were skipped. The reason is in the test report.")
            }
        }
    })
}

tasks.processResources {
    val pluginVersion = project.version.toString()
    inputs.property("version", pluginVersion)
    filesMatching("paper-plugin.yml") { expand("version" to pluginVersion) }
}

// The server only gets one jar, so the rules are packed into the plugin.
tasks.jar {
    archiveBaseName = "uhc"
    val core = project(":uhc-core").tasks.named<Jar>("jar")
    dependsOn(core)
    from(core.map { zipTree(it.archiveFile) }) { exclude("META-INF/**") }
}

/** Puts the default server settings in the run folder, without replacing settings that were changed there. */
val prepareServer = tasks.register<Copy>("prepareServer") {
    from("server")
    into(rootProject.layout.projectDirectory.dir("run"))
    eachFile { if (rootProject.file("run/$path").exists()) exclude() }
}

tasks.runServer {
    dependsOn(prepareServer)
    minecraftVersion(minecraftVersion)
    runDirectory = rootProject.layout.projectDirectory.dir("run")
    jvmArgs("-Xms4G", "-Xmx8G", "-Dcom.mojang.eula.agree=true", "-Duhc.data=${rootProject.file("Files/DIORITE")}")
    downloadPlugins {
        hangar("ViaVersion", "5.13.2")
        hangar("ViaBackwards", "5.13.2")
        // The ID of 1.5.123 for Paper. The version number alone also matches the Sponge version.
        modrinth("chunky", "OHR5NWjD")
        modrinth("simple-voice-chat", "bukkit-2.6.25")
    }
}
