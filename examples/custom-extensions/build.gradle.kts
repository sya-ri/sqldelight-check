plugins {
    kotlin("jvm") version "2.5.0"
    id("app.cash.sqldelight") version "2.4.1"
    id("dev.s7a.sqldelight.check")
}

dependencies {
    sqldelightCheckRuleSet("com.example:custom-ruleset:1.0.0")
    sqldelightCheckReporter("com.example:custom-reporter:1.0.0")
}

sqldelight {
    databases {
        create("Database") {
            packageName.set("com.example")
            srcDirs("src/main/sqldelight")
            dialect("app.cash.sqldelight:sqlite-3-38-dialect:2.4.1")
        }
    }
}

sqldelightCheck {
    rules {
        rule("example:no-select-star") {
            options.put("message", "Custom rules can read string options.")
        }
    }
    reports {
        report("example") {
            required.set(true)
            options.put("title", "Custom sqldelight-check report")
            outputFile.set(layout.buildDirectory.file("reports/sqldelight-check/custom.txt"))
            outputDirectory.set(layout.buildDirectory.dir("reports/sqldelight-check/custom"))
        }
    }
}
