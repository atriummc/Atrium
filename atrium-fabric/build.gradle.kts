plugins {
    id("net.fabricmc.fabric-loom")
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
    implementation("net.fabricmc:fabric-loader:${project.property("loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${project.property("fabric_api_version")}")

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
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(25)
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
    dependsOn(tasks.named("remapJar"))
    from(tasks.named("remapJar"))
    into(file("../target/${project.property("minecraft_version")}/fabric"))
}

tasks.named("build") {
    finalizedBy(tasks.named("copyArtifactToWorkspaceTarget"))
}