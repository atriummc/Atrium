plugins {
    id("fabric-loom") version "${loom_version}"
    id("maven-publish")
}

version = project.property("mod_version")!!
group = project.property("maven_group")!!

repositories {
    maven {
        url = uri("https://maven.fabricmc.net/")
    }
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:${project.property("minecraft_version")}")
    mappings("net.fabricmc:yarn:${project.property("yarn_mappings")}:v2")
    modImplementation("net.fabricmc:fabric-loader:${project.property("loader_version")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${project.property("fabric_api_version")}")

    // The common module is built by the main Atrium build. Keep this edition
    // independently runnable while accepting both the local snapshot name and
    // a future released common artifact.
    implementation(
        fileTree("../atrium-common/build/libs") {
            include("atrium-common-*.jar")
            exclude("*-sources.jar")
        }
    )
}

base {
    archivesName.set("atrium-${project.property("minecraft_version")}-fabric")
}

tasks.processResources {
    inputs.property("version", project.version)

    filesMatching("fabric.mod.json") {
        expand("version" to project.version)
    }
}

java {
    // Minecraft 1.21.1 is supported on Java 21. Java 25 is also supported by
    // this project when the launcher is run with JDK 25; bytecode remains 21.
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
    options.encoding = "UTF-8"
}

fabricApi {
    configureDataGeneration()
}

tasks.named<JavaExec>("runServer") {
    jvmArgs(
        "-Datrium.edition=fabric",
        "-Datrium.minecraft.version=${project.property("minecraft_version")}"
    )
}

tasks.named<Jar>("jar") {
    // Ship Atrium and the loader-neutral common classes only. Minecraft,
    // Fabric Loader, and Fabric API are supplied by the server runtime.
    from(
        fileTree("../atrium-common/build/libs") {
            include("atrium-common-*.jar")
            exclude("*-sources.jar")
        }.map { zipTree(it) }
    ) {
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    }

    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.register<Copy>("copyArtifactToWorkspaceTarget") {
    // The server runtime uses intermediary names. Copy the remapped production
    // jar; copying the plain Yarn-named jar makes bootstrap callbacks fail with
    // NoClassDefFoundError for classes such as ServerPlayNetworkHandler.
    dependsOn(tasks.named("remapJar"))
    from(tasks.named("remapJar"))
    into(file("../target/${project.property("minecraft_version")}/fabric"))
}

tasks.named("build") {
    finalizedBy(tasks.named("copyArtifactToWorkspaceTarget"))
}