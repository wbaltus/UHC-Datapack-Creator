plugins {
    application
}

dependencies {
    implementation(project(":uhc-core"))
}

application {
    mainClass = "uhc.tools.Main"
}

// The tools read and write the folder Files, and ask questions.
tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
    standardInput = System.`in`
}
