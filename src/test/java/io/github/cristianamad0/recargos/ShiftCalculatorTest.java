package io.github.cristianamad0.recargos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Expected amounts were computed independently with Python's decimal module. */
class ShiftCalculatorTest {

  private static final BigDecimal SMMLV_2026 = new BigDecimal("1750905");
  private static final Set<LocalDate> HOLIDAYS =
      Set.of(LocalDate.of(2025, 12, 25), LocalDate.of(2026, 8, 17));
  private final ShiftCalculator calc = new ShiftCalculator(HOLIDAYS::contains);

  private static LocalDateTime at(int y, int m, int d, int h) {
    return LocalDateTime.of(y, m, d, h, 0);
  }

  private static Duration hours(long h) {
    return Duration.ofHours(h);
  }

  /** A Sunday shift with a lunch break: 5 daytime and 3 night hours, all ordinary. */
  @Test
  void sundayShiftWithBreak() {
    List<WorkSegment> segments =
        calc.classify(
            List.of(
                new WorkPeriod(at(2026, 8, 2, 13), at(2026, 8, 2, 17)),
                new WorkPeriod(at(2026, 8, 2, 18), at(2026, 8, 2, 22))),
            hours(8));
    ShiftPay pay = calc.pay(segments, SMMLV_2026);
    assertEquals(hours(5), pay.hoursOf(HourType.SUNDAY_HOLIDAY_DAY));
    assertEquals(hours(3), pay.hoursOf(HourType.SUNDAY_HOLIDAY_NIGHT));
    assertEquals(new BigDecimal("68785.55"), pay.additionalPay());
    assertEquals(new BigDecimal("135486.70"), pay.valueOfAllHours());
    assertEquals(new BigDecimal("0.00"), pay.overtimePay());
  }

  /** Monday 10:00-21:00 with 8 ordinary hours: 1 h daytime overtime, 2 h night overtime. */
  @Test
  void overtimeAfterTheOrdinaryHours() {
    List<WorkSegment> segments = calc.classify(at(2026, 8, 3, 10), at(2026, 8, 3, 21), hours(8));
    assertEquals(
        List.of(
            new WorkSegment(at(2026, 8, 3, 10), at(2026, 8, 3, 18), HourType.ORDINARY_DAY),
            new WorkSegment(at(2026, 8, 3, 18), at(2026, 8, 3, 19), HourType.OVERTIME_DAY),
            new WorkSegment(at(2026, 8, 3, 19), at(2026, 8, 3, 21), HourType.OVERTIME_NIGHT)),
        segments);
    ShiftPay pay = calc.pay(segments, SMMLV_2026);
    assertEquals(new BigDecimal("39603.80"), pay.additionalPay());
    assertEquals(new BigDecimal("39603.80"), pay.overtimePay());
    assertEquals(new BigDecimal("106304.95"), pay.valueOfAllHours());
  }

  /** Saturday night into Sunday: the hours after midnight are Sunday hours. */
  @Test
  void crossingMidnightIntoSunday() {
    List<WorkSegment> segments = calc.classify(at(2026, 8, 15, 20), at(2026, 8, 16, 4), hours(8));
    ShiftPay pay = calc.pay(segments, SMMLV_2026);
    assertEquals(hours(4), pay.hoursOf(HourType.ORDINARY_NIGHT));
    assertEquals(hours(4), pay.hoursOf(HourType.SUNDAY_HOLIDAY_NIGHT));
    assertEquals(new BigDecimal("53360.91"), pay.additionalPay());
  }

  /** 24 Dec 2025 night started at 21:00; on 25 Dec (holiday) it started at 19:00. */
  @Test
  void nightStartChangeAndHolidays() {
    ShiftPay before = calc.pay(calc.classify(at(2025, 12, 24, 19), at(2025, 12, 24, 21), hours(2)), SMMLV_2026);
    assertEquals(hours(2), before.hoursOf(HourType.ORDINARY_DAY));
    ShiftPay after = calc.pay(calc.classify(at(2025, 12, 25, 19), at(2025, 12, 25, 21), hours(2)), SMMLV_2026);
    assertEquals(hours(2), after.hoursOf(HourType.SUNDAY_HOLIDAY_NIGHT));
    assertEquals(new BigDecimal("18304.92"), after.additionalPay());
  }

  /** The Sunday surcharge becomes 100 % on 1 July 2027. */
  @Test
  void sundaySurchargeByDate() {
    ShiftPay june = calc.pay(calc.classify(at(2027, 6, 27, 10), at(2027, 6, 27, 14), hours(4)), SMMLV_2026);
    ShiftPay july = calc.pay(calc.classify(at(2027, 7, 4, 10), at(2027, 7, 4, 14), hours(4)), SMMLV_2026);
    assertEquals(new BigDecimal("30015.51"), june.additionalPay());
    assertEquals(new BigDecimal("33350.57"), july.additionalPay());
  }

  @Test
  void holidaysFromThePredicateAndSundaysAutomatically() {
    assertEquals(true, calc.isSundayOrHoliday(LocalDate.of(2026, 8, 17)));
    assertEquals(true, calc.isSundayOrHoliday(LocalDate.of(2026, 8, 16)));
    assertEquals(false, calc.isSundayOrHoliday(LocalDate.of(2026, 8, 18)));
  }

  @Test
  void rejectsInvalidInput() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            calc.classify(
                List.of(
                    new WorkPeriod(at(2026, 8, 3, 8), at(2026, 8, 3, 12)),
                    new WorkPeriod(at(2026, 8, 3, 11), at(2026, 8, 3, 14))),
                hours(8)));
    assertThrows(
        IllegalArgumentException.class,
        () -> calc.classify(at(2026, 8, 3, 8), at(2026, 8, 3, 12), Duration.ofHours(-1)));
    assertThrows(
        IllegalArgumentException.class, () -> new WorkPeriod(at(2026, 8, 3, 8), at(2026, 8, 3, 8)));
  }
}
