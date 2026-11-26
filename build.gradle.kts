allprojects {
    group = "com.github.vectura.backend"
    version = "dev"
}

plugins {
    alias(libs.plugins.jetbrains.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(ktorLibs.plugins.ktor) apply false
    `maven-publish`
}