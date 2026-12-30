package dev.s7a.sqldelight.check.gradle

import dev.s7a.sqldelight.check.api.SourceFile
import dev.s7a.sqldelight.check.core.DialectRegistry
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import org.gradle.testfixtures.ProjectBuilder

class TaskAnalysisHelpersTest {
    private val project = ProjectBuilder.builder().build()

    @Test
    fun `analysis inputs keep each source file once in path order`() {
        val first = project.file("A.sq").apply { writeText("SELECT 1;\n") }
        val second = project.file("B.sq").apply { writeText("SELECT 2;\n") }

        val input = inputs(database("Database", second, first, second)).single()

        assertEquals(listOf(SourceFile("A.sq", "SELECT 1;\n"), SourceFile("B.sq", "SELECT 2;\n")), input.files)
    }

    @Test
    fun `analysis inputs keep databases with a shared source file separate`() {
        val file = project.file("Shared.sq").apply { writeText("SELECT 1;\n") }

        val inputs = inputs(database("PrimaryDatabase", file), database("ReportingDatabase", file))

        assertEquals(listOf("PrimaryDatabase", "ReportingDatabase"), inputs.map { it.database.name })
        assertEquals(listOf("Shared.sq", "Shared.sq"), inputs.map { it.files.single().path })
    }

    private fun database(name: String, vararg files: File): SqlDelightDatabaseSpec =
        project.objects.newInstance(SqlDelightDatabaseSpec::class.java).apply {
            this.name.set(name)
            dialectCoordinate.set("")
            sourceFiles.from(*files)
        }

    private fun inputs(vararg databases: SqlDelightDatabaseSpec) =
        buildAnalysisInputs(
            databases = databases.toList(),
            reportRoot = null,
            rootProjectDir = project.projectDir.canonicalPath,
            dialectRegistry = DialectRegistry.create(emptyList()),
        )
}
