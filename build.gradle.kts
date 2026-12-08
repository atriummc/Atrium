import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent

plugins {
    java
    id("io.papermc.paperweight.patcher") version "1.7.7"
}

allprojects {
    apply(plugin = "java")

    dependencyLocking {
        lockAllConfigurations()
    }

    java {
        toolchain {
            languageVersion = JavaLanguageVersion.of(21)
        }
    }
}


val paperMavenPublicUrl = "https://repo.papermc.io/repository/maven-public/"

subprojects {
    tasks.withType<JavaCompile>().configureEach {
        options.encoding = Charsets.UTF_8.name()
        options.release = 21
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
        mavenCentral()
        maven(paperMavenPublicUrl)
        maven("https://jitpack.io")
        maven("https://repo.lucko.me/")
    }
}

repositories {
    mavenCentral()
    maven(paperMavenPublicUrl) {
        content {
            onlyForConfigurations(configurations.paperclip.name)
        }
    }
}

dependencies {
    remapper("net.fabricmc:tiny-remapper:0.10.3:fat")
    decompiler("org.vineflower:vineflower:1.12.0")
    paperclip("io.papermc:paperclip:3.0.3")
}

paperweight {
    serverProject = project(":atrium-server")

    remapRepo = paperMavenPublicUrl
    decompileRepo = paperMavenPublicUrl

    usePaperUpstream(providers.gradleProperty("paperCommit")) {
        withPaperPatcher {
            apiPatchDir = layout.projectDirectory.dir("patches/api")
            apiOutputDir = layout.projectDirectory.dir("Atrium-API")

            serverPatchDir = layout.projectDirectory.dir("patches/server")
            serverOutputDir = layout.projectDirectory.dir("Atrium-Server")
        }

        patchTasks.register("generatedApi") {
            isBareDirectory = true
            upstreamDirPath = "paper-api-generator/generated"
            patchDir = layout.projectDirectory.dir("patches/generated-api")
            outputDir = layout.projectDirectory.dir("paper-api-generator/generated")
        }
    }
}

tasks.generateDevelopmentBundle {
//    apiCoordinates = "org.purpurmc.purpur:purpur-api"
    libraryRepositories = listOf(
        "https://repo.maven.apache.org/maven2/",
        paperMavenPublicUrl,
    )
}

// Produce the two directly executable hybrid server JARs after the normal
// root build has assembled the Fabric and NeoForge Atrium modules.
val packageHybridServer by tasks.registering(JavaExec::class) {
    group = "distribution"
    description = "Build the Atrium-Fabric and Atrium-NeoForge executable server JARs"
    dependsOn(":atrium-fabric:build", ":atrium-neoforge:build")
    dependsOn(":atrium-fabric:classes")

    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("io.github.atrium.build.HybridPackager")
    args(
        layout.projectDirectory.asFile.absolutePath,
        layout.projectDirectory.dir("target/1.21.1/hybrid").asFile.absolutePath,
    )
}

val packageHybrid by tasks.registering {
    group = "distribution"
    description = "Build the directly executable Fabric and NeoForge hybrid server JARs"
    dependsOn(packageHybridServer)
}

// A normal root build also produces the directly executable server artifacts.
tasks.named("build") {
    finalizedBy(packageHybrid)
}
