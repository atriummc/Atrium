import java.util.Locale

pluginManagement {
    repositories {
        gradlePluginPortal()
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://maven.neoforged.net/releases")
        maven("https://maven.fabricmc.net/")
    }
    plugins {
        id("net.fabricmc.fabric-loom") version providers.gradleProperty("loom_version").get()
        id("net.neoforged.moddev") version providers.gradleProperty("moddevgradle_version").get()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

if (!file(".git").exists()) {
    val errorText = """
        
        =====================[ ERROR ]=====================
         The AtriumMC project directory is not a properly cloned Git repository.
         
         In order to build AtriumMC from source you must clone
         the AtriumMC repository using Git, not download a code
         zip from GitHub.
         
         Built AtriumMC jars are available for download at
         https://github.com/atriummc/Atrium
         
         See https://github.com/atriummc/Atrium/blob/HEAD/CONTRIBUTING.md
         for further information on building and modifying AtriumMC.
        ===================================================
    """.trimIndent()
    error(errorText)
}

rootProject.name = "atrium"
for (name in listOf("atrium-common", "atrium-api", "atrium-server", "atrium-checkstyle")) {
    val projName = name.lowercase(Locale.ENGLISH)
    include(projName)
    findProject(":$projName")!!.projectDir = file(name)
}

for (name in listOf("atrium-fabric", "atrium-neoforge")) {
    val projName = name.lowercase(Locale.ENGLISH)
    include(projName)
    findProject(":$projName")!!.projectDir = file(name)
}

optionalInclude("test-plugin")

fun optionalInclude(name: String, op: (ProjectDescriptor.() -> Unit)? = null) {
    val settingsFile = file("$name.settings.gradle.kts")
    if (settingsFile.exists()) {
        apply(from = settingsFile)
        findProject(":$name")?.let { op?.invoke(it) }
    } else {
        settingsFile.writeText(
            """
            // Uncomment to enable the '$name' project
            // include(":$name")

            """.trimIndent()
        )
    }
}

gradle.lifecycle.beforeProject {
    val mcVersion = providers.gradleProperty("mcVersion").get().trim()
    val atriumChannel = providers.gradleProperty("channel").get().trim()
    val atriumBuildNumber = providers.environmentVariable("BUILD_NUMBER").orNull?.trim()?.toInt()
    val versionString = if (atriumBuildNumber == null) {
        "$mcVersion.local-SNAPSHOT"
    } else {
        "$mcVersion.build.$atriumBuildNumber-${atriumChannel.lowercase()}"
    }
    version = versionString
}
