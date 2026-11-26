plugins {
    alias(libs.plugins.jetbrains.jvm)
    `maven-publish`
}

group = "com.github.vectura.backend"
version = "dev"

repositories {
    mavenCentral()
    mavenLocal()
}

dependencies {
    implementation("org.apache.commons:commons-csv:1.14.1")
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.8.0")
    implementation("commons-io:commons-io:2.15.1")
}

kotlin {
    jvmToolchain(21)
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
        }
    }
}