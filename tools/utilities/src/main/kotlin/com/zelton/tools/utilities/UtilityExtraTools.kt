package com.zelton.tools.utilities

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
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.pow

class WorldClockTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.worldClock
    private val cities = listOf(
        "UTC" to "UTC",
        "New Delhi / Mumbai (IST)" to "Asia/Kolkata",
        "New York (EST/EDT)" to "America/New_York",
        "San Francisco (PST/PDT)" to "America/Los_Angeles",
        "London (GMT/BST)" to "Europe/London",
        "Berlin / Paris (CET)" to "Europe/Berlin",
        "Dubai (GST)" to "Asia/Dubai",
        "Singapore (SGT)" to "Asia/Singapore",
        "Tokyo (JST)" to "Asia/Tokyo",
        "Sydney (AEST/AEDT)" to "Australia/Sydney"
    )

    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val now = Instant.now()
        val use24 = request.optionString("format24", "24-Hour") == "24-Hour"
        val fmt = DateTimeFormatter.ofPattern(if (use24) "EEE, yyyy-MM-dd HH:mm:ss" else "EEE, yyyy-MM-dd hh:mm:ss a", Locale.US)
        val filter = request.textInput.trim().lowercase(Locale.ROOT)
        val matched = if (filter.isEmpty()) cities else cities.filter { (label, zone) ->
            label.lowercase(Locale.ROOT).contains(filter) || zone.lowercase(Locale.ROOT).contains(filter)
        }
        val list = if (matched.isNotEmpty()) matched else cities
        val out = list.joinToString("\n") { (label, zoneId) ->
            val zdt = now.atZone(ZoneId.of(zoneId))
            val off = zdt.offset.id.let { if (it == "Z") "UTC+0" else "UTC$it" }
            "${label.padEnd(28)} | ${zdt.format(fmt)} ($off)"
        }
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Zones", list.size.toString())))
    }
}

class TimeZoneConverterTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.timeZoneConvert
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim()
        if (raw.isEmpty()) return ToolExecutionResult.Error("Enter date & time as 'YYYY-MM-DD HH:MM'")
        val fromId = request.optionString("fromZone", "Asia/Kolkata")
        val toId = request.optionString("toZone", "America/New_York")
        val parsed = runCatching {
            LocalDateTime.parse(raw.replace('T', ' '), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        }.getOrElse {
            runCatching { LocalDateTime.parse(raw) }.getOrNull()
        } ?: return ToolExecutionResult.Error("Use format 'YYYY-MM-DD HH:MM' (e.g. 2026-12-21 14:30)")

        val srcZdt = ZonedDateTime.of(parsed, ZoneId.of(fromId))
        val dstZdt = srcZdt.withZoneSameInstant(ZoneId.of(toId))
        val fmt = DateTimeFormatter.ofPattern("EEE, yyyy-MM-dd HH:mm (z / O)", Locale.US)
        val diffHours = (dstZdt.offset.totalSeconds - srcZdt.offset.totalSeconds) / 3600.0
        val out = buildString {
            appendLine("Source: ${srcZdt.format(fmt)}")
            appendLine("Target: ${dstZdt.format(fmt)}")
            appendLine("Offset Difference: ${if (diffHours >= 0) "+" else ""}${String.format(Locale.US, "%.1f", diffHours)} hr(s)")
            appendLine("Unix Epoch (sec): ${srcZdt.toEpochSecond()}")
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            out,
            stats = listOf(StatItem("Target", dstZdt.format(DateTimeFormatter.ofPattern("HH:mm z", Locale.US))))
        )
    }
}

class LoanEmiCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.loanEmi
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val p = request.optionString("principal", "500000").trim().toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() }
            ?: return ToolExecutionResult.Error("Principal must be > 0")
        val annualRate = request.optionString("annualRate", "8.5").trim().toDoubleOrNull()?.takeIf { it >= 0 && it.isFinite() }
            ?: return ToolExecutionResult.Error("Interest rate must be >= 0")
        val n = request.optionString("tenureMonths", "60").trim().toIntOrNull()?.takeIf { it in 1..600 }
            ?: return ToolExecutionResult.Error("Tenure months must be between 1 and 600")

        val r = (annualRate / 12.0) / 100.0
        val emi = if (r == 0.0) p / n else {
            val factor = (1.0 + r).pow(n)
            p * r * factor / (factor - 1.0)
        }
        val totalPayment = emi * n
        val totalInterest = totalPayment - p

        var balance = p
        val yearlyRows = mutableListOf<String>()
        var yearPrincipal = 0.0
        var yearInterest = 0.0
        for (m in 1..n) {
            val interestM = balance * r
            val principalM = emi - interestM
            balance = (balance - principalM).coerceAtLeast(0.0)
            yearPrincipal += principalM
            yearInterest += interestM
            if (m % 12 == 0 || m == n) {
                val yr = (m + 11) / 12
                yearlyRows.add("Year $yr: Principal ${fmtMoney(yearPrincipal)} | Interest ${fmtMoney(yearInterest)} | Ending Bal ${fmtMoney(balance)}")
                yearPrincipal = 0.0
                yearInterest = 0.0
            }
        }

        val out = buildString {
            appendLine("Monthly EMI: ${fmtMoney(emi)}")
            appendLine("Loan Principal: ${fmtMoney(p)}")
            appendLine("Total Interest Payable: ${fmtMoney(totalInterest)}")
            appendLine("Total Amount Payable: ${fmtMoney(totalPayment)}")
            appendLine()
            appendLine("Yearly Amortization Summary:")
            yearlyRows.forEach { appendLine("• $it") }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            out,
            stats = listOf(
                StatItem("Monthly EMI", fmtMoney(emi)),
                StatItem("Total Interest", fmtMoney(totalInterest))
            )
        )
    }
}

class SimpleInterestCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.simpleInterest
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val p = request.optionString("principal", "10000").trim().toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() }
            ?: return ToolExecutionResult.Error("Principal must be > 0")
        val r = request.optionString("rate", "7.5").trim().toDoubleOrNull()?.takeIf { it >= 0 && it.isFinite() }
            ?: return ToolExecutionResult.Error("Rate must be >= 0")
        val t = request.optionString("years", "3").trim().toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() }
            ?: return ToolExecutionResult.Error("Time (years) must be > 0")

        val si = (p * r * t) / 100.0
        val total = p + si
        val out = buildString {
            appendLine("Principal (P): ${fmtMoney(p)}")
            appendLine("Annual Rate (R): ${String.format(Locale.US, "%.2f", r)}%")
            appendLine("Time (T): ${String.format(Locale.US, "%.2f", t)} year(s)")
            appendLine("Simple Interest (P·R·T / 100): ${fmtMoney(si)}")
            appendLine("Total Maturity Amount: ${fmtMoney(total)}")
            appendLine("Annual Interest Earned: ${fmtMoney(si / t)}")
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            out,
            stats = listOf(StatItem("Interest", fmtMoney(si)), StatItem("Total", fmtMoney(total)))
        )
    }
}

class CompoundInterestCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = UtilityDescriptors.compoundInterest
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val p = request.optionString("principal", "10000").trim().toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() }
            ?: return ToolExecutionResult.Error("Principal must be > 0")
        val rPct = request.optionString("rate", "8.0").trim().toDoubleOrNull()?.takeIf { it >= 0 && it.isFinite() }
            ?: return ToolExecutionResult.Error("Rate must be >= 0")
        val t = request.optionString("years", "5").trim().toDoubleOrNull()?.takeIf { it > 0 && it <= 100 && it.isFinite() }
            ?: return ToolExecutionResult.Error("Years must be between 0 and 100")
        val freqStr = request.optionString("frequency", "Monthly (12)")
        val n = when {
            freqStr.contains("365") -> 365
            freqStr.contains("12") -> 12
            freqStr.contains("4") -> 4
            freqStr.contains("2") -> 2
            else -> 1
        }
        val r = rPct / 100.0
        val amount = p * (1.0 + r / n).pow(n * t)
        val ci = amount - p
        val effectiveApy = ((1.0 + r / n).pow(n) - 1.0) * 100.0

        val yearly = (1..t.toInt().coerceAtMost(25)).map { yr ->
            val aYr = p * (1.0 + r / n).pow(n * yr)
            "Year $yr: Balance ${fmtMoney(aYr)} (Gain +${fmtMoney(aYr - p)})"
        }

        val out = buildString {
            appendLine("Principal: ${fmtMoney(p)}")
            appendLine("Rate: ${String.format(Locale.US, "%.2f", rPct)}% ($freqStr)")
            appendLine("Compound Interest: ${fmtMoney(ci)}")
            appendLine("Final Balance: ${fmtMoney(amount)}")
            appendLine("Effective Annual Yield (APY): ${String.format(Locale.US, "%.3f", effectiveApy)}%")
            if (yearly.isNotEmpty()) {
                appendLine()
                appendLine("Year-by-Year Growth:")
                yearly.forEach { appendLine("• $it") }
            }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            out,
            stats = listOf(StatItem("Interest", fmtMoney(ci)), StatItem("Final", fmtMoney(amount)))
        )
    }
}

private fun fmtMoney(v: Double): String = String.format(Locale.US, "%,.2f", v)

@Module
@InstallIn(SingletonComponent::class)
abstract class UtilityExtraToolsBindModule {
    @Binds @IntoMap @StringKey("util_world_clock") abstract fun b11(t: WorldClockTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_timezone_convert") abstract fun b12(t: TimeZoneConverterTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_loan_emi") abstract fun b13(t: LoanEmiCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_simple_interest") abstract fun b14(t: SimpleInterestCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("util_compound_interest") abstract fun b15(t: CompoundInterestCalculatorTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object UtilityExtraDescriptorsModule {
    @Provides @IntoSet fun d11(): ToolDefinition = UtilityDescriptors.worldClock
    @Provides @IntoSet fun d12(): ToolDefinition = UtilityDescriptors.timeZoneConvert
    @Provides @IntoSet fun d13(): ToolDefinition = UtilityDescriptors.loanEmi
    @Provides @IntoSet fun d14(): ToolDefinition = UtilityDescriptors.simpleInterest
    @Provides @IntoSet fun d15(): ToolDefinition = UtilityDescriptors.compoundInterest
}
