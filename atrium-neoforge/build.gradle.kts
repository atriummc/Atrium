plugins {
    alias(libs.plugins.neoforge.moddev)
    id("maven-publish")
}

version = libs.versions.mod.version.get()
group = "io.github.fassionfruit.atrium.neoforge"

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":atrium-common"))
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
    classpath += project(":atrium-common").sourceSets.main.get().output
}

tasks.named("classes") {
    doLast {
        copy {
            from(project(":atrium-common").sourceSets.main.get().output)
            into(layout.buildDirectory.dir("classes/java/main"))
        }
    }
}

base {
    archivesName.set("atrium-${project.property("minecraft_version")}-neoforge")
}

tasks.named<Jar>("jar") {
    from(project(":atrium-common").sourceSets.main.get().output) {
        // Youer supplies the Bukkit/Spigot API in hybrid NeoForge servers.
        exclude("org/bukkit/**")
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.register<Copy>("copyArtifactToWorkspaceTarget") {
    dependsOn(tasks.named("jar"))
    from(tasks.named("jar"))
    into(file("../target/${project.property("minecraft_version")}/neoforge"))
}

java {
    toolchain {
        languageVersion.set(
            JavaLanguageVersion.of(project.property("java_version").toString().toInt())
        )
    }
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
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
