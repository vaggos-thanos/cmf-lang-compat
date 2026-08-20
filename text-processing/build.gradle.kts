plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.icu4j)
    testImplementation(libs.junit.jupiter)
}

tasks.test {
    useJUnitPlatform()
}
