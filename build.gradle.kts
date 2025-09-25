plugins {
    id("java")
}

group = "org.example"
version = "1.0-SNAPSHOT"

val jadex_version = "4.0.241"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    implementation("org.activecomponents.jadex:jadex-distribution-minimal:$jadex_version")
}

tasks.test {
    useJUnitPlatform()
}
