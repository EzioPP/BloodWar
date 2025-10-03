plugins {
    id("java")
    id("application")
}

group = "org.example"
version = "1.0-SNAPSHOT"

val jadex_version = "4.0.241"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(11)) // Jadex 4.x needs Java 11
    }
}

repositories {
    mavenCentral()
    maven("https://www.activecomponents.org/maven2") // official Jadex repo
}

dependencies {
    // Core Jadex runtime + tools
    implementation("org.activecomponents.jadex:jadex-commons:$jadex_version")
    implementation("org.activecomponents.jadex:jadex-bridge:$jadex_version")
    implementation("org.activecomponents.jadex:jadex-kernel-bdiv3:$jadex_version")
    implementation("org.activecomponents.jadex:jadex-micro:$jadex_version")
    implementation("org.activecomponents.jadex:jadex-tools:$jadex_version")

    // Logging
    implementation("org.slf4j:slf4j-simple:2.0.16")

    // Tests
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    // Your main class
    mainClass.set("org.bloodwar.military.MilitarySimulationMain")
}

tasks.test {
    useJUnitPlatform()
}
