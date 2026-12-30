plugins {
    `java-library`
    kotlin("jvm") version "2.5.0"
}

group = "com.example"
version = "1.0.0"

dependencies {
    compileOnly("dev.s7a:sqldelight-check-reporter-api:0.3.4")
}
