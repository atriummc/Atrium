plugins {
    `java-library`
}

repositories { mavenCentral() }

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.4")
}

tasks.test {
    useJUnitPlatform()

    // Keep the test worker pointed at this project's compiled test output.
    // The root Paperweight build configures Java for every project, and the
    // default inferred test classpath can otherwise omit testClassesDirs.
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = files(
        sourceSets.test.get().output,
        configurations.testRuntimeClasspath
    )
    include("**/*Test.class")
}

java {
    withSourcesJar()
}
