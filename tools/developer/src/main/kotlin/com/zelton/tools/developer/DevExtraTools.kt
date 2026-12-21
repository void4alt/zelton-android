package com.zelton.tools.developer

import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Color
import com.zelton.core.io.SafFileHelper
import com.zelton.core.io.SqlStatementHelper
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ZeltonTool
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet
import dagger.multibindings.StringKey
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

class HtmlPreviewTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = DevDescriptors.htmlPreview
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter HTML markup to preview")
        val out = saf.createOutputFile("preview.html")
        out.writeText(request.textInput, Charsets.UTF_8)
        return ToolExecutionResult.FileOutput(
            files = listOf(GeneratedFile(out.absolutePath, out.name, "text/html", out.length())),
            stats = listOf(StatItem("Bytes", out.length().toString())),
            message = "HTML snapshot ready"
        )
    }
}

class CssGradientTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.cssGradient
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val type = request.optionString("type", "Linear")
        val angle = request.optionInt("angle", 135)
        val c1 = request.optionString("color1", "#F59E0B").trim()
        val c2 = request.optionString("color2", "#EA580C").trim()
        val c3 = request.optionString("color3", "").trim()
        val stops = listOf(c1, c2, c3).filter { it.isNotEmpty() }.joinToString(", ")
        val cssFn = when (type) {
            "Radial" -> "radial-gradient(circle, $stops)"
            "Conic" -> "conic-gradient(from ${angle}deg, $stops)"
            else -> "linear-gradient(${angle}deg, $stops)"
        }
        val css = """
            .zelton-gradient {
              background: $c1;
              background: $cssFn;
            }
        """.trimIndent()
        return ToolExecutionResult.TextOutput(css, extension = "css", mimeType = "text/css")
    }
}

class CssShadowTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.cssShadow
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val ox = request.optionInt("offsetX", 0)
        val oy = request.optionInt("offsetY", 12)
        val blur = request.optionInt("blur", 28)
        val spread = request.optionInt("spread", -4)
        val opacity = request.optionFloat("opacity", 0.25f)
        val inset = request.optionBoolean("inset", false)
        val prefix = if (inset) "inset " else ""
        val rule = "${prefix}${ox}px ${oy}px ${blur}px ${spread}px rgba(15, 23, 42, ${String.format(Locale.US, "%.2f", opacity)})"
        val css = """
            .zelton-card {
              box-shadow: $rule;
              -webkit-box-shadow: $rule;
            }
        """.trimIndent()
        return ToolExecutionResult.TextOutput(css, extension = "css", mimeType = "text/css")
    }
}

class CssFlexboxTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.cssFlexbox
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val dir = request.optionString("direction", "row")
        val justify = request.optionString("justify", "space-between")
        val align = request.optionString("align", "center")
        val wrap = request.optionString("wrap", "wrap")
        val gap = request.optionInt("gap", 16)
        val css = """
            .flex-container {
              display: flex;
              flex-direction: $dir;
              justify-content: $justify;
              align-items: $align;
              flex-wrap: $wrap;
              gap: ${gap}px;
            }
        """.trimIndent()
        return ToolExecutionResult.TextOutput(css, extension = "css", mimeType = "text/css")
    }
}

class CssGridTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.cssGrid
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val cols = request.optionInt("columns", 3).coerceIn(1, 12)
        val rows = request.optionInt("rows", 2).coerceIn(1, 12)
        val gap = request.optionInt("gap", 16)
        val responsive = request.optionBoolean("responsive", false)
        val colRule = if (responsive) "repeat(auto-fit, minmax(220px, 1fr))" else "repeat($cols, minmax(0, 1fr))"
        val css = """
            .grid-container {
              display: grid;
              grid-template-columns: $colRule;
              grid-template-rows: repeat($rows, auto);
              gap: ${gap}px;
            }
        """.trimIndent()
        return ToolExecutionResult.TextOutput(css, extension = "css", mimeType = "text/css")
    }
}

class SvgOptimizerTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.svgOptimizer
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Paste SVG markup to optimize")
        if (!request.textInput.contains("<svg", ignoreCase = true)) {
            return ToolExecutionResult.Error("Input must contain an <svg> element")
        }
        val stripScripts = request.optionBoolean("stripScripts", true)
        val optimized = SvgEngine.optimizeSvg(request.textInput, stripScripts)
        val before = request.textInput.toByteArray().size
        val after = optimized.toByteArray().size
        val savedPct = if (before > 0) ((before - after) * 100.0 / before).toInt() else 0
        return ToolExecutionResult.TextOutput(
            text = optimized,
            extension = "svg",
            mimeType = "image/svg+xml",
            stats = listOf(StatItem("Before", "$before B"), StatItem("After", "$after B"), StatItem("Saved", "$savedPct%"))
        )
    }
}

class SvgToPngTool @Inject constructor(private val saf: SafFileHelper) : ZeltonTool {
    override val definition = DevDescriptors.svgToPng
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Paste SVG markup to rasterize")
        val size = request.optionInt("sizePx", 512).coerceIn(32, 2048)
        val bg = when (request.optionString("background", "Transparent")) {
            "White" -> Color.WHITE
            "Dark" -> Color.rgb(18, 22, 31)
            else -> Color.TRANSPARENT
        }
        return try {
            val bmp = SvgEngine.rasterizeToPngBitmap(request.textInput, size, size, bg)
            val out = saf.createOutputFile("svg_raster_${size}px.png")
            try {
                out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            } finally {
                bmp.recycle()
            }
            ToolExecutionResult.FileOutput(
                files = listOf(GeneratedFile(out.absolutePath, out.name, "image/png", out.length())),
                stats = listOf(StatItem("Size", "${size}×${size} px")),
                message = "Rasterized SVG to ${size}×${size} PNG"
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("SVG rasterization failed: ${e.message}")
        }
    }
}

class JsPlaygroundTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.jsPlayground
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter JavaScript code")
        return ToolExecutionResult.TextOutput(
            text = "Open this tool in the interactive JS Sandbox panel to execute inside an isolated WebView engine.",
            extension = "js",
            mimeType = "application/javascript"
        )
    }
}

class PythonPlaygroundTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.pythonPlayground
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter Python code to run offline")
        return try {
            val res = PythonSubsetVm().run(request.textInput)
            val output = buildString {
                if (res.stdout.isNotEmpty()) appendLine(res.stdout)
                if (res.stdout.isEmpty() && res.lastValue != null) appendLine(res.lastValue)
                if (res.stdout.isEmpty() && res.lastValue == null) appendLine("(Executed cleanly with no output)")
            }.trimEnd()
            ToolExecutionResult.TextOutput(
                text = output,
                stats = listOf(StatItem("Steps", res.stepsExecuted.toString()), StatItem("Runtime", "Offline Subset VM"))
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("Python Error: ${e.message}")
        }
    }
}

class SqlPlaygroundTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.sqlPlayground
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val sql = request.textInput.trim()
        if (sql.isEmpty()) return ToolExecutionResult.Error("Enter SQL query")
        val db = SQLiteDatabase.create(null)
        return try {
            seedSampleTables(db)
            val statements = splitSqlStatements(sql)
            val outputs = mutableListOf<String>()
            var lastRows = 0
            for (stmt in statements) {
                if (SqlStatementHelper.isQueryStatement(stmt)) {
                    db.rawQuery(stmt, null).use { cursor ->
                        val cols = cursor.columnNames
                        val rows = mutableListOf<List<String>>()
                        while (cursor.moveToNext()) {
                            rows.add((0 until cols.size).map { i -> cursor.getString(i) ?: "NULL" })
                        }
                        lastRows = rows.size
                        outputs.add(formatAsciiTable(cols.toList(), rows))
                    }
                } else {
                    db.execSQL(stmt)
                    outputs.add("OK: $stmt")
                }
            }
            ToolExecutionResult.TextOutput(
                text = outputs.joinToString("\n\n"),
                stats = listOf(StatItem("Statements", statements.size.toString()), StatItem("Rows", lastRows.toString()))
            )
        } catch (e: Exception) {
            ToolExecutionResult.Error("SQLite Error: ${e.message}")
        } finally {
            db.close()
        }
    }

    companion object {
        fun seedSampleTables(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE students (id INTEGER PRIMARY KEY, name TEXT, major TEXT, gpa REAL)")
            db.execSQL("INSERT INTO students VALUES (1,'Ada','CS',3.95),(2,'Ravi','AI',3.82),(3,'Maya','ECE',3.70),(4,'Leo','CS',3.60)")
            db.execSQL("CREATE TABLE orders (id INTEGER PRIMARY KEY, student_id INTEGER, item TEXT, amount REAL)")
            db.execSQL("INSERT INTO orders VALUES (101,1,'Keyboard',79.5),(102,2,'Notebook',12.0),(103,1,'Monitor',240.0)")
        }

        fun splitSqlStatements(sql: String): List<String> =
            SqlStatementHelper.splitStatements(sql)

        fun formatAsciiTable(cols: List<String>, rows: List<List<String>>): String {
            if (cols.isEmpty()) return "(0 columns)"
            val widths = cols.indices.map { i ->
                maxOf(cols[i].length, rows.maxOfOrNull { it.getOrElse(i) { "" }.length } ?: 0).coerceAtMost(28)
            }
            fun fmtRow(cells: List<String>) = cells.mapIndexed { i, c ->
                c.take(28).padEnd(widths[i])
            }.joinToString(" | ")
            val sep = widths.joinToString("-+-") { "-".repeat(it) }
            return buildString {
                appendLine(fmtRow(cols))
                appendLine(sep)
                if (rows.isEmpty()) appendLine("(0 rows)")
                else rows.forEach { appendLine(fmtRow(it)) }
            }.trimEnd()
        }
    }
}

class CronExpressionTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.cronGen
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val expr = request.textInput.trim().ifBlank {
            when (request.optionString("preset", "Every 15 Minutes")) {
                "Every Minute" -> "* * * * *"
                "Hourly at :00" -> "0 * * * *"
                "Daily at 09:00" -> "0 9 * * *"
                "Weekdays at 08:30" -> "30 8 * * 1-5"
                else -> "*/15 * * * *"
            }
        }
        val fields = expr.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (fields.size != 5) return ToolExecutionResult.Error("Expected 5-field UNIX cron: 'min hour dom month dow'")
        return try {
            val mins = parseCronField(fields[0], 0, 59)
            val hours = parseCronField(fields[1], 0, 23)
            val doms = parseCronField(fields[2], 1, 31)
            val months = parseCronField(fields[3], 1, 12)
            val dows = parseCronField(fields[4], 0, 7).map { if (it == 7) 0 else it }.toSet()

            val nextRuns = mutableListOf<String>()
            var cursor = ZonedDateTime.now(ZoneId.systemDefault()).withSecond(0).withNano(0).plusMinutes(1)
            var checked = 0
            val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm (EEE)", Locale.US)
            while (nextRuns.size < 6 && checked < 60 * 24 * 60) {
                checked++
                val dowCron = cursor.dayOfWeek.value % 7 // Sun=0, Mon=1..Sat=6
                if (cursor.minute in mins && cursor.hour in hours && cursor.dayOfMonth in doms && cursor.monthValue in months && dowCron in dows) {
                    nextRuns.add(cursor.format(fmt))
                }
                cursor = cursor.plusMinutes(1)
            }

            val out = buildString {
                appendLine("Cron: $expr")
                appendLine("Fields: min=${fields[0]} | hour=${fields[1]} | day=${fields[2]} | month=${fields[3]} | weekday=${fields[4]}")
                appendLine()
                appendLine("Next 6 Scheduled Runs:")
                if (nextRuns.isEmpty()) appendLine("• No run found within next 60 days")
                else nextRuns.forEach { appendLine("• $it") }
            }.trimEnd()
            ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Next", nextRuns.firstOrNull() ?: "None")))
        } catch (e: Exception) {
            ToolExecutionResult.Error("Invalid cron expression: ${e.message}")
        }
    }

    private fun parseCronField(token: String, min: Int, max: Int): Set<Int> {
        val out = LinkedHashSet<Int>()
        for (part in token.split(',')) {
            val stepSplit = part.split('/')
            val step = if (stepSplit.size == 2) stepSplit[1].toInt().also { require(it > 0) } else 1
            val rangePart = stepSplit[0]
            val (start, end) = when {
                rangePart == "*" -> min to max
                rangePart.contains('-') -> {
                    val ab = rangePart.split('-')
                    require(ab.size == 2)
                    ab[0].toInt() to ab[1].toInt()
                }
                else -> {
                    val v = rangePart.toInt()
                    v to if (stepSplit.size == 2) max else v
                }
            }
            require(start in min..max && end in min..max && start <= end) { "Value out of bounds [$min..$max] in '$token'" }
            var cur = start
            while (cur <= end) {
                out.add(cur)
                cur += step
            }
        }
        return out
    }
}

class IpAddressInfoTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.ipInfo
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim().substringBefore('/')
        if (raw.isEmpty()) return ToolExecutionResult.Error("Enter an IPv4 or IPv6 address")
        if (!isLiteralIp(raw)) return ToolExecutionResult.Error("Enter a numeric IPv4 or IPv6 literal (offline inspection does not perform DNS)")
        return try {
            val addr = InetAddress.getByName(raw)
            val bytes = addr.address
            val version = if (addr is Inet4Address) "IPv4 (32-bit)" else "IPv6 (128-bit)"
            val scope = buildList {
                if (addr.isLoopbackAddress) add("Loopback")
                if (addr.isSiteLocalAddress) add("Private (RFC1918 / Site-Local)")
                if (addr.isLinkLocalAddress) add("Link-Local")
                if (addr.isMulticastAddress) add("Multicast")
                if (addr.isAnyLocalAddress) add("Unspecified (Any Local)")
                if (isEmpty()) add("Global / Public Unicast")
            }.joinToString(", ")

            val extra = if (addr is Inet4Address) {
                val u32 = ((bytes[0].toLong() and 0xFF) shl 24) or
                    ((bytes[1].toLong() and 0xFF) shl 16) or
                    ((bytes[2].toLong() and 0xFF) shl 8) or
                    (bytes[3].toLong() and 0xFF)
                val binary = bytes.joinToString(".") { String.format("%8s", (it.toInt() and 0xFF).toString(2)).replace(' ', '0') }
                val ptr = bytes.reversed().joinToString(".") { (it.toInt() and 0xFF).toString() } + ".in-addr.arpa"
                "Integer: $u32\nHex: 0x${u32.toString(16).uppercase(Locale.ROOT)}\nBinary: $binary\nReverse PTR: $ptr"
            } else {
                val fullHex = (addr as Inet6Address).address.toList().chunked(2).joinToString(":") { (a, b) ->
                    String.format(Locale.US, "%02x%02x", a.toInt() and 0xFF, b.toInt() and 0xFF)
                }
                "Expanded IPv6: $fullHex"
            }
            val text = "Address: ${addr.hostAddress}\nVersion: $version\nClassification: $scope\n$extra"
            ToolExecutionResult.TextOutput(text, stats = listOf(StatItem("Version", if (addr is Inet4Address) "IPv4" else "IPv6")))
        } catch (e: Exception) {
            ToolExecutionResult.Error("Invalid IP address: ${e.message}")
        }
    }

    private fun isLiteralIp(s: String): Boolean {
        val ipv4 = Regex("^(\\d{1,3}\\.){3}\\d{1,3}$")
        if (ipv4.matches(s)) {
            return s.split('.').all { it.toIntOrNull()?.let { n -> n in 0..255 } == true }
        }
        return s.contains(':') && s.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '.' }
    }
}

class Ipv4SubnetCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.ipv4Subnet
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim()
        val parts = raw.split('/')
        if (parts.size != 2) return ToolExecutionResult.Error("Enter CIDR notation e.g. 192.168.1.42/24")
        val octets = parts[0].split('.').mapNotNull { it.toIntOrNull()?.takeIf { n -> n in 0..255 } }
        val prefix = parts[1].toIntOrNull()?.takeIf { it in 0..32 }
        if (octets.size != 4 || prefix == null) return ToolExecutionResult.Error("Invalid IPv4 CIDR '$raw'")

        val ip = ((octets[0].toLong() shl 24) or (octets[1].toLong() shl 16) or (octets[2].toLong() shl 8) or octets[3].toLong()) and 0xFFFFFFFFL
        val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        val wildcard = mask xor 0xFFFFFFFFL
        val network = ip and mask
        val broadcast = network or wildcard
        val totalAddrs = 1L shl (32 - prefix)
        val usableHosts = when (prefix) {
            32 -> 1L
            31 -> 2L
            else -> (totalAddrs - 2L).coerceAtLeast(0L)
        }
        val firstHost = if (prefix >= 31) network else network + 1L
        val lastHost = if (prefix >= 31) broadcast else broadcast - 1L

        fun fmtIp(v: Long): String = "${(v ushr 24) and 0xFF}.${(v ushr 16) and 0xFF}.${(v ushr 8) and 0xFF}.${v and 0xFF}"

        val out = buildString {
            appendLine("CIDR: ${fmtIp(ip)}/$prefix")
            appendLine("Network Address: ${fmtIp(network)}")
            appendLine("Broadcast Address: ${fmtIp(broadcast)}")
            appendLine("Subnet Mask: ${fmtIp(mask)}")
            appendLine("Wildcard Mask: ${fmtIp(wildcard)}")
            appendLine("Usable Range: ${fmtIp(firstHost)} – ${fmtIp(lastHost)}")
            appendLine("Usable Hosts: $usableHosts (Total IPs: $totalAddrs)")
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(StatItem("Network", "${fmtIp(network)}/$prefix"), StatItem("Hosts", usableHosts.toString()))
        )
    }
}

class NetworkPortReferenceTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.portRef
    private val ports = listOf(
        Triple(20, "TCP", "FTP Data"),
        Triple(21, "TCP", "FTP Control"),
        Triple(22, "TCP", "SSH / SFTP / SCP"),
        Triple(23, "TCP", "Telnet (insecure)"),
        Triple(25, "TCP", "SMTP Mail Transfer"),
        Triple(53, "TCP/UDP", "DNS Domain Name System"),
        Triple(67, "UDP", "DHCP Server"),
        Triple(80, "TCP", "HTTP Web"),
        Triple(110, "TCP", "POP3 Mail"),
        Triple(123, "UDP", "NTP Network Time"),
        Triple(143, "TCP", "IMAP Mail"),
        Triple(389, "TCP/UDP", "LDAP Directory"),
        Triple(443, "TCP/UDP", "HTTPS / HTTP3 QUIC"),
        Triple(445, "TCP", "SMB File Sharing"),
        Triple(465, "TCP", "SMTPS"),
        Triple(587, "TCP", "SMTP Submission"),
        Triple(636, "TCP", "LDAPS"),
        Triple(993, "TCP", "IMAPS"),
        Triple(1433, "TCP", "Microsoft SQL Server"),
        Triple(1521, "TCP", "Oracle DB"),
        Triple(2049, "TCP/UDP", "NFS"),
        Triple(3000, "TCP", "Dev Server (Node/Grafana)"),
        Triple(3306, "TCP", "MySQL / MariaDB"),
        Triple(3389, "TCP/UDP", "RDP Remote Desktop"),
        Triple(5000, "TCP", "Flask / Registry"),
        Triple(5432, "TCP", "PostgreSQL"),
        Triple(5672, "TCP", "RabbitMQ AMQP"),
        Triple(6379, "TCP", "Redis"),
        Triple(8000, "TCP", "HTTP Dev / Django"),
        Triple(8080, "TCP", "HTTP Alt / Proxy"),
        Triple(8443, "TCP", "HTTPS Alt"),
        Triple(9000, "TCP", "SonarQube / MinIO"),
        Triple(9092, "TCP", "Apache Kafka"),
        Triple(27017, "TCP", "MongoDB")
    )

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val q = request.textInput.trim().lowercase(Locale.ROOT)
        val hits = if (q.isEmpty()) ports else ports.filter { (p, proto, desc) ->
            p.toString().contains(q) || proto.lowercase(Locale.ROOT).contains(q) || desc.lowercase(Locale.ROOT).contains(q)
        }
        if (hits.isEmpty()) return ToolExecutionResult.Error("No port matched '$q'")
        val out = hits.joinToString("\n") { (p, proto, desc) ->
            "${p.toString().padEnd(6)} | ${proto.padEnd(7)} | $desc"
        }
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Ports", hits.size.toString())))
    }
}

class MarkdownTableGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = DevDescriptors.markdownTable
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter rows (comma, tab, or pipe separated)")
        val align = request.optionString("align", "Left")
        val rows = request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { line ->
            val sep = when {
                line.contains('\t') -> '\t'
                line.contains('|') -> '|'
                else -> ','
            }
            line.split(sep).map { it.trim() }
        }
        val colCount = rows.maxOf { it.size }.coerceAtLeast(1)
        val normalized = rows.map { r -> (0 until colCount).map { r.getOrElse(it) { "" } } }
        val widths = (0 until colCount).map { c -> normalized.maxOf { it[c].length }.coerceAtLeast(3) }

        fun alignToken(w: Int): String = when (align) {
            "Center" -> ":" + "-".repeat((w - 2).coerceAtLeast(1)) + ":"
            "Right" -> "-".repeat((w - 1).coerceAtLeast(2)) + ":"
            else -> "-".repeat(w)
        }

        val out = buildString {
            appendLine("| " + normalized.first().mapIndexed { i, v -> v.padEnd(widths[i]) }.joinToString(" | ") + " |")
            appendLine("| " + widths.map { alignToken(it) }.joinToString(" | ") + " |")
            normalized.drop(1).forEach { row ->
                appendLine("| " + row.mapIndexed { i, v -> v.padEnd(widths[i]) }.joinToString(" | ") + " |")
            }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(out, extension = "md", mimeType = "text/markdown", stats = listOf(StatItem("Cols", colCount.toString()), StatItem("Rows", (normalized.size - 1).coerceAtLeast(0).toString())))
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DevExtraToolsBindModule {
    @Binds @IntoMap @StringKey("dev_html_preview") abstract fun b25(t: HtmlPreviewTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_css_gradient") abstract fun b26(t: CssGradientTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_css_shadow") abstract fun b27(t: CssShadowTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_css_flexbox") abstract fun b28(t: CssFlexboxTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_css_grid") abstract fun b29(t: CssGridTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_svg_optimizer") abstract fun b30(t: SvgOptimizerTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_svg_to_png") abstract fun b31(t: SvgToPngTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_js_playground") abstract fun b32(t: JsPlaygroundTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_python_playground") abstract fun b33(t: PythonPlaygroundTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_sql_playground") abstract fun b34(t: SqlPlaygroundTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_cron_gen") abstract fun b35(t: CronExpressionTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_ip_info") abstract fun b36(t: IpAddressInfoTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_ipv4_subnet") abstract fun b37(t: Ipv4SubnetCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_port_ref") abstract fun b38(t: NetworkPortReferenceTool): ZeltonTool
    @Binds @IntoMap @StringKey("dev_markdown_table") abstract fun b39(t: MarkdownTableGeneratorTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object DevExtraDescriptorsModule {
    @Provides @IntoSet fun d25(): ToolDefinition = DevDescriptors.htmlPreview
    @Provides @IntoSet fun d26(): ToolDefinition = DevDescriptors.cssGradient
    @Provides @IntoSet fun d27(): ToolDefinition = DevDescriptors.cssShadow
    @Provides @IntoSet fun d28(): ToolDefinition = DevDescriptors.cssFlexbox
    @Provides @IntoSet fun d29(): ToolDefinition = DevDescriptors.cssGrid
    @Provides @IntoSet fun d30(): ToolDefinition = DevDescriptors.svgOptimizer
    @Provides @IntoSet fun d31(): ToolDefinition = DevDescriptors.svgToPng
    @Provides @IntoSet fun d32(): ToolDefinition = DevDescriptors.jsPlayground
    @Provides @IntoSet fun d33(): ToolDefinition = DevDescriptors.pythonPlayground
    @Provides @IntoSet fun d34(): ToolDefinition = DevDescriptors.sqlPlayground
    @Provides @IntoSet fun d35(): ToolDefinition = DevDescriptors.cronGen
    @Provides @IntoSet fun d36(): ToolDefinition = DevDescriptors.ipInfo
    @Provides @IntoSet fun d37(): ToolDefinition = DevDescriptors.ipv4Subnet
    @Provides @IntoSet fun d38(): ToolDefinition = DevDescriptors.portRef
    @Provides @IntoSet fun d39(): ToolDefinition = DevDescriptors.markdownTable
}
