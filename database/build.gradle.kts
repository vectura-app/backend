plugins {
    alias(libs.plugins.jetbrains.jvm)
    alias(libs.plugins.kotlin.serialization)
}

group = "com.github.vectura.backend"
version = "dev"

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":parser"))
    implementation(libs.koin.core)

    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")

    // Exposed ORM
    implementation("org.jetbrains.exposed:exposed-core:1.3.0")
    implementation("org.jetbrains.exposed:exposed-dao:1.3.0")
    implementation("org.jetbrains.exposed:exposed-jdbc:1.3.0")
    implementation("org.jetbrains.exposed:exposed-kotlin-datetime:1.3.0")

    // PostgreSQL driver
    implementation("org.postgresql:postgresql:42.7.4")

    // Logging
    implementation("ch.qos.logback:logback-classic:1.5.18")

    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

tasks.test {
    useJUnitPlatform()
}
