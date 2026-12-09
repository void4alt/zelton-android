package app.zelton

import app.zelton.tools.engine.CsvEngine
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CsvEngineTest {

    @Test
    fun detectsDelimiters() {
        assertThat(CsvEngine.detectDelimiter("a,b,c\n1,2,3")).isEqualTo(',')
        assertThat(CsvEngine.detectDelimiter("a;b;c\n1;2;3")).isEqualTo(';')
        assertThat(CsvEngine.detectDelimiter("a\tb\tc\n1\t2\t3")).isEqualTo('\t')
    }

    @Test
    fun parsesQuotedFieldsWithCommasAndNewlines() {
        val csv = "name,note\n\"Smith, J\",\"line1\nline2\"\n"
        val rows = CsvEngine.parse(csv)
        assertThat(rows).hasSize(2)
        assertThat(rows[1][0]).isEqualTo("Smith, J")
        assertThat(rows[1][1]).isEqualTo("line1\nline2")
    }

    @Test
    fun handlesEscapedQuotes() {
        val csv = "a,b\n\"say \"\"hi\"\"\",2"
        val rows = CsvEngine.parse(csv)
        assertThat(rows[1][0]).isEqualTo("say \"hi\"")
    }

    @Test
    fun serializesWithQuoting() {
        val rows = listOf(listOf("plain", "has,comma"), listOf("he said \"yo\"", "line\nbreak"))
        val csv = CsvEngine.serialize(rows)
        assertThat(csv).contains("\"has,comma\"")
        assertThat(CsvEngine.parse(csv)).isEqualTo(rows)
    }

    @Test
    fun convertsCsvToJson() {
        val csv = "name,age\nAda,36\nGrace,45"
        val json = CsvEngine.csvToJson(csv, true).getOrThrow()
        assertThat(json).contains("\"name\": \"Ada\"")
        assertThat(json).contains("\"age\": \"45\"")
    }

    @Test
    fun convertsJsonToCsv() {
        val json = "[{\"a\":1,\"b\":\"two\"},{\"a\":3,\"b\":\"four\"}]"
        val csv = CsvEngine.jsonToCsv(json).getOrThrow()
        assertThat(csv).isEqualTo("a,b\n1,two\n3,four")
    }

    @Test
    fun cleansAndDedupesRows() {
        val csv = "a,b\n 1 , 2 \n1,2\n\n"
        val cleaned = CsvEngine.clean(csv, trimCells = true, dropEmptyRows = true, dedupeRows = true)
        assertThat(cleaned).isEqualTo("a,b\n1,2")
    }

    @Test
    fun mergesDocuments() {
        val a = "x,y\n1,2"
        val b = "x,y\n3,4"
        val merged = CsvEngine.merge(listOf(a, b), true).getOrThrow()
        assertThat(merged).isEqualTo("x,y\n1,2\n3,4")
    }

    @Test
    fun splitsIntoChunksWithHeader() {
        val csv = "h\n1\n2\n3\n4\n5"
        val chunks = CsvEngine.split(csv, 2, true)
        assertThat(chunks).hasSize(3)
        assertThat(chunks[0]).isEqualTo("h\n1\n2")
        assertThat(chunks[2]).isEqualTo("h\n5")
    }

    @Test
    fun generatesSqlInsert() {
        val csv = "name,age\nAda,36\nO'Brien,40"
        val sql = CsvEngine.sqlInsert(csv, "people", false).getOrThrow()
        assertThat(sql).contains("INSERT INTO people (name, age) VALUES ('Ada', 36);")
        assertThat(sql).contains("'O''Brien'")
    }
}
