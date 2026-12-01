import io.papermc.paperweight.checkstyle.PaperCheckstyleExt
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent

plugins {
    java // TODO java launcher tasks
    id("io.papermc.paperweight.patcher") version "2.0.0-beta.24"
}

val paperMavenPublicUrl = "https://repo.papermc.io/repository/maven-public/"

paperweight {
    upstreams.paper {
        ref = providers.gradleProperty("paperCommit")

        patchFile {
            path = "paper-server/build.gradle.kts"
            outputFile = file("atrium-server/build.gradle.kts")
            patchFile = file("atrium-server/build.gradle.kts.patch")
        }
        patchFile {
            path = "paper-api/build.gradle.kts"
            outputFile = file("atrium-api/build.gradle.kts")
            patchFile = file("atrium-api/build.gradle.kts.patch")
        }
        patchFile {
            path = "paper-checkstyle/build.gradle.kts"
            outputFile = file("atrium-checkstyle/build.gradle.kts")
            patchFile = file("atrium-checkstyle/build.gradle.kts.patch")
        }
        patchDir("paperApi") {
            upstreamPath = "paper-api"
            excludes = setOf("build.gradle.kts")
            patchesDir = file("atrium-api/paper-patches")
            outputDir = file("paper-api")
        }
        patchDir("paperServer") {
            upstreamPath = "paper-server"
            patchesDir = file("atrium-server/paper-patches")
            outputDir = file("paper-server")
        }
        patchDir("paperCheckstyle") {
            upstreamPath = "paper-checkstyle"
            excludes = setOf("build.gradle.kts")
            patchesDir = file("atrium-checkstyle/paper-patches")
            outputDir = file("paper-checkstyle")
        }
        patchDir("paperCheckstyleConfig") {
            upstreamPath = ".checkstyle"
            patchesDir = file("atrium-checkstyle/config-patches")
            outputDir = file(".checkstyle")
        }
    }
}

subprojects {
    apply {
        plugin("java-library")
        plugin("maven-publish")
        if (project.name != "atrium-common") {
            plugin("io.papermc.paperweight.paper-checkstyle")
        }
    }

    extensions.configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(25)
        }
    }

    dependencies {
        if (project.name != "atrium-common") {
            "checkstyle"(project(":atrium-checkstyle"))
        }
    }

    tasks.withType<JavaCompile> {
        options.encoding = Charsets.UTF_8.name()
        options.release = 25
        options.isFork = true
        options.compilerArgs.addAll(listOf("-Xlint:-deprecation", "-Xlint:-removal"))
        if (project.name == "atrium-common") {
            options.release = 21
        }
    }
    tasks.withType<Javadoc> {
        options.encoding = Charsets.UTF_8.name()
    }
    tasks.withType<ProcessResources> {
        filteringCharset = Charsets.UTF_8.name()
    }
    tasks.withType<Test> {
        testLogging {
            showStackTraces = true
            exceptionFormat = TestExceptionFormat.FULL
            events(TestLogEvent.STANDARD_OUT)
        }
    }

    repositories {
        mavenLocal()
        mavenCentral()
        maven(paperMavenPublicUrl)
    }
    
}

tasks.register("printMinecraftVersion") {
    doLast {
        println(providers.gradleProperty("mcVersion").get().trim())
    }
}

tasks.register("printAtriumVersion") {
    doLast {
        println(project.version)
    }
}

// Compatibility alias for older Paperweight build instructions.
// The current Paperweight task is :atrium-server:createBundlerJar.
tasks.register("createMojmapBundlerJar") {
    group = "build"
    description = "Build the Mojang-mapped bundler jar (compatibility alias)"
    dependsOn(":atrium-server:createBundlerJar")
}
