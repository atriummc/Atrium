plugins {
    id("net.neoforged.moddev")
    id("maven-publish")
}

version = project.property("mod_version")!!
group = project.property("maven_group")!!

repositories {
    mavenCentral()
}

val commonJar = fileTree("../atrium-common/build/libs") {
    include("atrium-common-*.jar")
    exclude("*-sources.jar")
}

dependencies {
    implementation(commonJar)
}

neoForge {
    version = project.property("neoforge_version")!!.toString()
    validateAccessTransformers = true

    runs {
        create("server") {
            server()
            programArgument("--nogui")
            gameDirectory = project.file("run/server")
        }
    }

    mods {
        create("atrium_neoforge") {
            sourceSet(sourceSets.main.get())
        }
    }
}

tasks.withType<JavaExec>().configureEach {
    classpath += fileTree("../atrium-common/build/libs") {
        include("atrium-common-*.jar")
        exclude("*-sources.jar")
    }
}

tasks.named("classes") {
    doLast {
        copy {
            from(commonJar.map { zipTree(it) })
            into(layout.buildDirectory.dir("classes/java/main"))
        }
    }
}

base {
    archivesName.set("atrium-${project.property("minecraft_version")}-neoforge")
}

tasks.named<Jar>("jar") {
    from(commonJar.map { zipTree(it) })
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.register<Copy>("copyArtifactToWorkspaceTarget") {
    dependsOn(tasks.named("jar"))
    from(tasks.named("jar"))
    into(file("../target/${project.property("minecraft_version")}/neoforge"))
}

var javaVersion = project.property("java_version").toString().toInt()
java {
    toolchain {
        languageVersion.set(
            JavaLanguageVersion.of(javaVersion)
        )
    }
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(javaVersion)
    options.encoding = "UTF-8"
}

publishing {
    publications {
        register<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
}

tasks.named("build") {
    finalizedBy(tasks.named("copyArtifactToWorkspaceTarget"))
}