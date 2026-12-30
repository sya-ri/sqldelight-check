# Build a reporter

A reporter receives the diagnostics after rule execution and writes them in a format your tools consume.
The [example reporter](https://github.com/sya-ri/sqldelight-check/tree/main/examples/custom-extensions/custom-reporter)
writes a title, the diagnostic count and one line per finding.

## Compile against the reporter API

Add this dependency in a JVM library. The plugin supplies the API at runtime.

```kotlin
dependencies {
    compileOnly("dev.s7a:sqldelight-check-reporter-api:0.3.4")
}
```

## Write the report

Use `output.file()` for the primary file. For a report with assets, `output.file("assets/report.css")`
creates a path relative to the configured output directory. Close each stream when writing finishes.

<<< ../examples/custom-extensions/custom-reporter/src/main/kotlin/com/example/sqldelight/reporter/ExampleReporter.kt{kotlin}

The `title` option is optional. A report with zero diagnostics still records the title and count.

## Register the provider

`ReporterProvider.id` is the name the consuming project uses in `reports`. The provider receives the
configured options as a string map and passes it to the reporter.

<<< ../examples/custom-extensions/custom-reporter/src/main/kotlin/com/example/sqldelight/reporter/ExampleReporterProvider.kt{kotlin}

Create the service file in the reporter library at this path.

```text
src/main/resources/META-INF/services/dev.s7a.sqldelight.check.reporter.api.ReporterProvider
```

Put the provider class name on its own line so Java `ServiceLoader` can discover it.

```text
com.example.sqldelight.reporter.ExampleReporterProvider
```

## Enable the output in Gradle

Use `sqldelightCheckReporter` for the artifact and `report("example")` for the provider ID.
Replace the coordinate with the one you publish.

```kotlin
dependencies {
    sqldelightCheckReporter("com.example:custom-reporter:1.0.0")
}

sqldelightCheck {
    reports {
        report("example") {
            required.set(true)
            options.put("title", "Custom sqldelight-check report")
            outputFile.set(layout.buildDirectory.file("reports/sqldelight-check/custom.txt"))
            outputDirectory.set(layout.buildDirectory.dir("reports/sqldelight-check/custom"))
        }
    }
}
```

If you also distribute a Gradle plugin, you can expose typed options in a `ReporterExtension`
subclass. Override `resolvedOptions()` to merge `super.resolvedOptions()` with your typed values
converted to strings. The built-in
[JSON extension](https://github.com/sya-ri/sqldelight-check/blob/main/gradle-plugin/src/main/kotlin/dev/s7a/sqldelight/check/gradle/JsonReporterExtension.kt)
maps `prettyPrint` this way.

## Verify the result

From the repository root, run the included consumer with its [custom rule](./rule-set-authors.md).

```sh
./gradlew -p examples/custom-extensions sqldelightCheck
cat examples/custom-extensions/build/reports/sqldelight-check/custom.txt
```

Look for the configured title and a line beginning with `example:no-select-star`. If the standard files
are present but `custom.txt` is missing, check the service file in the reporter JAR, the configured ID
and `required.set(true)`. See [reports and CI](./reports.md) for uploading the result after a failed check.
