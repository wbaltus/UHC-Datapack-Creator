plugins {
    id("xyz.jpenilla.run-paper") version "3.2.0"
}

val minecraftVersion = "1.21.11"

dependencies {
    implementation(project(":uhc-core"))
    compileOnly("io.papermc.paper:paper-api:$minecraftVersion-R0.1-SNAPSHOT")

    testImplementation("io.papermc.paper:paper-api:$minecraftVersion-R0.1-SNAPSHOT")
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v1.21:4.116.3")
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
        hangar("ViaVersion", "5.7.1")
        hangar("ViaBackwards", "5.7.1")
        // The ID of 1.4.40 for Paper. The version number alone also matches the Sponge version.
        modrinth("chunky", "P3y2MXnd")
        modrinth("simple-voice-chat", "bukkit-2.6.11")
    }
}
