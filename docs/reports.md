# Reports and CI

After running `./gradlew sqldelightCheck`, look in `build/reports/sqldelight-check/` inside the
checked Gradle module. The check and fix tasks write the reports before they fail on errors.
After a fix, the reports describe the remaining diagnostics.

## Choose an output

| Reporter | Default | Output file | Contents |
| --- | --- | --- | --- |
| `json` | On | `report.json` | Summary and diagnostics for scripts |
| `sarif` | On | `report.sarif` | SARIF 2.1.0 results for code scanning |
| `text` | On | `report.text` | Count, locations and messages in plain text |
| `html` | Off | `report.html` | An interactive list with source excerpts |
| `markdown` | Off | `report.markdown` | A summary and table suitable for a CI job |
| `github-annotations` | On in GitHub Actions | `report.github-annotations` | Workflow commands for file and line annotations |

To review a failure in a browser, enable HTML in `build.gradle.kts`. This example also enables
Markdown for the job summary and formats JSON and SARIF for easier inspection.

```kotlin
sqldelightCheck {
    reports {
        html {
            required.set(true)
        }
        markdown {
            required.set(true)
        }
        json {
            prettyPrint.set(true)
        }
        sarif {
            prettyPrint.set(true)
        }
    }
}
```

Run the check and open `build/reports/sqldelight-check/report.html`. Use `outputFile` to
change the location of a single report. Reporters that create additional files can also
use `outputDirectory`.

![HTML report with rule IDs, source locations and a preview of the affected SQL](./assets/html-report.png)

## Show findings in GitHub Actions

Add these steps after checkout and Java setup. For an Android or multi-module build,
change the task path and the `reports` directory together, for example to
`:app:sqldelightCheck` and `app/build/reports/sqldelight-check`.

```yaml
- name: Check SQLDelight files
  run: ./gradlew sqldelightCheck

- name: Show SQL diagnostics
  if: always()
  run: |
    reports=build/reports/sqldelight-check
    if [ -f "$reports/report.github-annotations" ]; then
      cat "$reports/report.github-annotations"
    fi
    if [ -f "$reports/report.markdown" ]; then
      cat "$reports/report.markdown" >> "$GITHUB_STEP_SUMMARY"
    fi

- name: Save reports
  if: always()
  uses: actions/upload-artifact@v7
  with:
    name: sqldelight-check
    path: build/reports/sqldelight-check/
```

The plugin enables the annotation reporter when `GITHUB_ACTIONS=true`. Printing its output
turns the commands into annotations. The Markdown file is present only if you enabled that
reporter. Use `githubAnnotations { required.set(false) }` inside `reports` to opt out.

## Resolve paths in a nested checkout

SARIF and annotations use paths relative to `GITHUB_WORKSPACE` on GitHub Actions. Locally they
use the Gradle root project. If Gradle lives under `android/` but reviewers see paths from the
repository root, run the following from the checkout root.

```sh
./android/gradlew -p android -PsqldelightCheck.reportRoot="$PWD" sqldelightCheck
```

If you need a different format, [implement a reporter](./reporter-authors.md) and load it through
`sqldelightCheckReporter`.
