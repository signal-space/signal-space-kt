plugins {
    kotlin("jvm") version "2.0.21"
    kotlin("plugin.serialization") version "2.0.21"
}

group = "io.github.signalspace"
version = "0.4.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    compileOnly("io.github.lazily:lazily-kt:0.36.1")
    testImplementation("org.jetbrains.kotlin:kotlin-test")
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(21)
}

extensions.extraProperties["signalSpaceSpecVersion"] = "0.4.0"
extensions.extraProperties["signalSpaceSpecRepository"] = "https://github.com/signal-space/signal-space-spec"
