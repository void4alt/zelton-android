package app.zelton

import app.zelton.tools.engine.AgeEngine
import app.zelton.tools.engine.CalculatorEngine
import app.zelton.tools.engine.DateCalcEngine
import app.zelton.tools.engine.PercentageEngine
import app.zelton.tools.engine.RandomEngine
import app.zelton.tools.engine.TemperatureEngine
import app.zelton.tools.engine.UnitCategory
import app.zelton.tools.engine.UnitEngine
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class UnitEnginesTest {

    private val epsilon = 1e-9

    @Test
    fun convertsLengthAndMass() {
        assertThat(UnitEngine.convert(UnitCategory.LENGTH, 1.0, "Kilometers", "Meters").getOrThrow()).isWithin(epsilon).of(1000.0)
        val miles = UnitEngine.convert(UnitCategory.LENGTH, 5.0, "Miles", "Kilometers").getOrThrow()
        assertThat(miles).isWithin(1e-6).of(8.04672)
        val pounds = UnitEngine.convert(UnitCategory.MASS, 1.0, "Pounds", "Kilograms").getOrThrow()
        assertThat(pounds).isWithin(1e-6).of(0.45359237)
    }

    @Test
    fun convertsDataUnits() {
        assertThat(UnitEngine.convert(UnitCategory.DATA, 1.0, "Gibibytes (1024)", "Bytes").getOrThrow()).isWithin(epsilon).of(1073741824.0)
        assertThat(UnitEngine.convert(UnitCategory.DATA, 1.0, "Kilobytes (1000)", "Bytes").getOrThrow()).isWithin(epsilon).of(1000.0)
    }

    @Test
    fun formatsValues() {
        assertThat(UnitEngine.format(0.0)).isEqualTo("0")
        assertThat(UnitEngine.format(1234.567)).isEqualTo("1234.57")
        assertThat(UnitEngine.format(0.5)).isEqualTo("0.5")
    }

    @Test
    fun convertsTemperatures() {
        assertThat(TemperatureEngine.convert(0.0, "Celsius", "Fahrenheit")).isWithin(epsilon).of(32.0)
        assertThat(TemperatureEngine.convert(100.0, "Celsius", "Kelvin")).isWithin(epsilon).of(373.15)
        assertThat(TemperatureEngine.convert(212.0, "Fahrenheit", "Celsius")).isWithin(1e-9).of(100.0)
        assertThat(TemperatureEngine.isValid(-300.0, "Celsius")).isFalse()
    }

    @Test
    fun computesPercentages() {
        assertThat(PercentageEngine.percentOf(15.0, 200.0)).isWithin(epsilon).of(30.0)
        assertThat(PercentageEngine.whatPercent(50.0, 200.0)).isWithin(epsilon).of(25.0)
        assertThat(PercentageEngine.change(100.0, 125.0)).isWithin(epsilon).of(25.0)
        assertThat(PercentageEngine.change(0.0, 5.0).isNaN()).isTrue()
    }

    @Test
    fun computesAge() {
        val result = AgeEngine.calculate(LocalDate.of(2000, 1, 1), LocalDate.of(2026, 1, 1))
        assertThat(result.years).isEqualTo(26)
        assertThat(result.months).isEqualTo(0)
        assertThat(result.totalDays).isEqualTo(9497)
    }

    @Test
    fun computesDateMath() {
        assertThat(DateCalcEngine.add(LocalDate.of(2024, 1, 31), 1, "Months")).isEqualTo(LocalDate.of(2024, 2, 29))
        val diff = DateCalcEngine.difference(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31))
        assertThat(diff["Days"]).isEqualTo(30)
        assertThat(diff["Weeks"]).isEqualTo(4)
    }

    @Test
    fun generatesRandomNumbers() {
        val result = RandomEngine.generate(1.0, 10.0, 10, 0, true, Random(3))
        assertThat(result.error).isNull()
        assertThat(result.values).hasSize(10)
        assertThat(result.values.toSet()).hasSize(10)
        result.values.forEach { value ->
            val number = value.toInt()
            assertThat(number).isAtLeast(1)
            assertThat(number).isAtMost(10)
        }
    }

    @Test
    fun randomRejectsImpossibleUniqueness() {
        val result = RandomEngine.generate(1.0, 2.0, 5, 0, true, Random(1))
        assertThat(result.error).isNotNull()
    }

    @Test
    fun evaluatesArithmetic() {
        assertThat(CalculatorEngine.evaluate("2 + 3 * 4")).isWithin(epsilon).of(14.0)
        assertThat(CalculatorEngine.evaluate("(2 + 3) * 4")).isWithin(epsilon).of(20.0)
        assertThat(CalculatorEngine.evaluate("2 ^ 10")).isWithin(epsilon).of(1024.0)
        assertThat(CalculatorEngine.evaluate("-5 + 10")).isWithin(epsilon).of(5.0)
        assertThat(CalculatorEngine.evaluate("sqrt(16) + abs(-2)")).isWithin(epsilon).of(6.0)
        assertThat(CalculatorEngine.evaluate("sin(0)")).isWithin(epsilon).of(0.0)
    }

    @Test
    fun calculatorRejectsDivisionByZero() {
        try {
            CalculatorEngine.evaluate("1 / 0")
            throw AssertionError("expected failure")
        } catch (e: Exception) {
            assertThat(e).hasMessageThat().contains("Division by zero")
        }
    }
}
