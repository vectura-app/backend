plugins {
    alias(libs.plugins.jetbrains.jvm)
    application
}

group = "com.github.vectura.backend"
version = "dev"

application {
    mainClass = "com.github.vectura.backend.core.MainKt"
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
    implementation(libs.koin.core)

    implementation("tools.jackson.core:jackson-databind:3.2.0")
    implementation("tools.jackson.dataformat:jackson-dataformat-yaml:3.2.0")
    implementation("tools.jackson.module:jackson-module-kotlin:3.2.0")
    implementation("io.github.cdimascio:dotenv-java:3.0.0")
    implementation("ch.qos.logback:logback-classic:1.6.7")
    implementation("org.jetbrains.exposed:exposed-jdbc:1.3.0")
    implementation("com.cronutils:cron-utils:9.2.1")

    implementation(project(":parser"))
    implementation(project(":database"))
    implementation(project(":api"))
}

kotlin {
    jvmToolchain(21)
}

tasks.test {
    useJUnitPlatform()
}
