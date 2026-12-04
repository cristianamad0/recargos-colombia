package io.github.cristianamad0.recargos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LaborRulesTest {

  private static LaborRules on(int y, int m, int d) {
    return LaborRules.on(LocalDate.of(y, m, d));
  }

  @Test
  void weeklyHoursStepDownEachFifteenthOfJuly() {
    assertEquals(48, on(2023, 7, 14).maxWeeklyHours());
    assertEquals(47, on(2023, 7, 15).maxWeeklyHours());
    assertEquals(46, on(2024, 7, 15).maxWeeklyHours());
    assertEquals(44, on(2025, 7, 15).maxWeeklyHours());
    assertEquals(44, on(2026, 7, 14).maxWeeklyHours());
    assertEquals(42, on(2026, 7, 15).maxWeeklyHours());
    assertEquals(240, on(2023, 1, 1).monthlyHoursDivisor());
    assertEquals(220, on(2026, 1, 1).monthlyHoursDivisor());
    assertEquals(210, on(2027, 1, 1).monthlyHoursDivisor());
  }

  @Test
  void nightStartsAtSevenSinceChristmas2025() {
    assertEquals(LocalTime.of(21, 0), on(2025, 12, 24).nightStart());
    assertEquals(LocalTime.of(19, 0), on(2025, 12, 25).nightStart());
    assertTrue(on(2026, 1, 5).isNight(LocalTime.of(19, 0)));
    assertTrue(on(2026, 1, 5).isNight(LocalTime.of(5, 59)));
    assertFalse(on(2026, 1, 5).isNight(LocalTime.of(6, 0)));
    assertFalse(on(2026, 1, 5).isNight(LocalTime.of(18, 59)));
  }

  @Test
  void sundaySurchargeRisesEachFirstOfJuly() {
    assertEquals(new BigDecimal("0.75"), on(2025, 6, 30).sundayHolidaySurcharge());
    assertEquals(new BigDecimal("0.80"), on(2025, 7, 1).sundayHolidaySurcharge());
    assertEquals(new BigDecimal("0.80"), on(2026, 6, 30).sundayHolidaySurcharge());
    assertEquals(new BigDecimal("0.90"), on(2026, 7, 1).sundayHolidaySurcharge());
    assertEquals(new BigDecimal("0.90"), on(2027, 6, 30).sundayHolidaySurcharge());
    assertEquals(new BigDecimal("1.00"), on(2027, 7, 1).sundayHolidaySurcharge());
  }

  /** Published values for the 2026 minimum wage: $7.959 until 14 July, $8.338 from 15 July. */
  @Test
  void hourlyRateOfTheMinimumWage() {
    BigDecimal smmlv = MinimumWage.monthly(2026).orElseThrow();
    assertEquals(
        new BigDecimal("7959"), on(2026, 7, 14).hourlyRate(smmlv).setScale(0, RoundingMode.HALF_UP));
    assertEquals(
        new BigDecimal("8338"), on(2026, 7, 15).hourlyRate(smmlv).setScale(0, RoundingMode.HALF_UP));
    assertEquals(Optional.empty(), MinimumWage.monthly(2027));
  }

  @Test
  void surchargesAddUp() {
    LaborRules rules = on(2026, 8, 1);
    assertEquals(new BigDecimal("0"), HourType.ORDINARY_DAY.surcharge(rules));
    assertEquals(new BigDecimal("0.35"), HourType.ORDINARY_NIGHT.surcharge(rules));
    assertEquals(new BigDecimal("0.90"), HourType.SUNDAY_HOLIDAY_DAY.surcharge(rules));
    assertEquals(new BigDecimal("1.25"), HourType.SUNDAY_HOLIDAY_NIGHT.surcharge(rules));
    assertEquals(new BigDecimal("0.25"), HourType.OVERTIME_DAY.surcharge(rules));
    assertEquals(new BigDecimal("0.75"), HourType.OVERTIME_NIGHT.surcharge(rules));
    assertEquals(new BigDecimal("1.15"), HourType.OVERTIME_SUNDAY_HOLIDAY_DAY.surcharge(rules));
    assertEquals(new BigDecimal("1.65"), HourType.OVERTIME_SUNDAY_HOLIDAY_NIGHT.surcharge(rules));
    // Published value: daytime overtime on a Sunday with the 2026 minimum wage is about $17.926.
    BigDecimal hour = rules.hourlyRate(MinimumWage.monthly(2026).orElseThrow());
    assertEquals(
        new BigDecimal("17926"),
        hour.multiply(new BigDecimal("2.15")).setScale(0, RoundingMode.HALF_UP));
  }

  @Test
  void rejectsUnsupportedDates() {
    assertThrows(IllegalArgumentException.class, () -> on(2022, 12, 31));
  }
}
