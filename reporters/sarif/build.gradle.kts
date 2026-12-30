plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":api"))
    implementation(project(":reporter-api"))
    implementation(libs.kotlinx.serialization.json)
    testImplementation(kotlin("test"))
}

tasks.processResources {
    val reporterVersion = project.version.toString()
    inputs.property("reporterVersion", reporterVersion)
    filesMatching("META-INF/sqldelight-check-sarif.version") {
        expand("version" to reporterVersion)
    }
}

tasks.test {
    systemProperty("sqldelightCheck.version", project.version.toString())
}
