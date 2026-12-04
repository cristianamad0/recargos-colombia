package io.github.cristianamad0.recargos;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/**
 * The Colombian labor parameters in force on a given date.
 *
 * <ul>
 *   <li>Maximum weekly hours (Ley 2101 de 2021): 48, then 47 from 15 July 2023, 46 from 15 July
 *       2024, 44 from 15 July 2025 and 42 from 15 July 2026.
 *   <li>Monthly hours divisor for the hourly rate: weekly hours / 6 × 30 (240, 235, 230, 220, 210).
 *   <li>Night work (Ley 2466 de 2025): from 21:00 until 24 December 2025, from 19:00 since 25
 *       December 2025; it always ends at 06:00.
 *   <li>Sunday and holiday surcharge (Ley 2466 de 2025): 75 %, then 80 % from 1 July 2025, 90 % from
 *       1 July 2026 and 100 % from 1 July 2027.
 *   <li>Night surcharge 35 %, daytime overtime 25 %, night overtime 75 % (Código Sustantivo del
 *       Trabajo, art. 168).
 * </ul>
 *
 * <p>Supported dates start on 1 January 2023. Dates after the last known change use the latest
 * values; check for new versions when the law changes.
 *
 * @see <a href="https://www.funcionpublica.gov.co/eva/gestornormativo/norma.php?i=166506">Ley 2101
 *     de 2021</a>
 */
public final class LaborRules {

  /** First supported date. */
  public static final LocalDate FIRST_SUPPORTED_DATE = LocalDate.of(2023, 1, 1);

  /** Night surcharge on ordinary hours: 35 %. */
  public static final BigDecimal NIGHT_SURCHARGE = new BigDecimal("0.35");

  /** Daytime overtime surcharge: 25 %. */
  public static final BigDecimal DAY_OVERTIME_SURCHARGE = new BigDecimal("0.25");

  /** Night overtime surcharge: 75 % (it does not add the 35 % night surcharge). */
  public static final BigDecimal NIGHT_OVERTIME_SURCHARGE = new BigDecimal("0.75");

  /** Night work always ends at 06:00. */
  public static final LocalTime NIGHT_END = LocalTime.of(6, 0);

  private static final LocalDate WEEK_47 = LocalDate.of(2023, 7, 15);
  private static final LocalDate WEEK_46 = LocalDate.of(2024, 7, 15);
  private static final LocalDate WEEK_44 = LocalDate.of(2025, 7, 15);
  private static final LocalDate WEEK_42 = LocalDate.of(2026, 7, 15);
  private static final LocalDate NIGHT_FROM_19 = LocalDate.of(2025, 12, 25);
  private static final LocalDate SUNDAY_80 = LocalDate.of(2025, 7, 1);
  private static final LocalDate SUNDAY_90 = LocalDate.of(2026, 7, 1);
  private static final LocalDate SUNDAY_100 = LocalDate.of(2027, 7, 1);

  private final LocalDate date;
  private final int maxWeeklyHours;
  private final LocalTime nightStart;
  private final BigDecimal sundayHolidaySurcharge;

  private LaborRules(
      LocalDate date, int maxWeeklyHours, LocalTime nightStart, BigDecimal sundaySurcharge) {
    this.date = date;
    this.maxWeeklyHours = maxWeeklyHours;
    this.nightStart = nightStart;
    this.sundayHolidaySurcharge = sundaySurcharge;
  }

  /**
   * Returns the rules in force on a date.
   *
   * @param date the date the work happens
   * @return the rules
   * @throws IllegalArgumentException if the date is before {@link #FIRST_SUPPORTED_DATE}
   */
  public static LaborRules on(LocalDate date) {
    Objects.requireNonNull(date, "date");
    if (date.isBefore(FIRST_SUPPORTED_DATE)) {
      throw new IllegalArgumentException("Dates before " + FIRST_SUPPORTED_DATE + " are not supported");
    }
    int weekly;
    if (date.isBefore(WEEK_47)) {
      weekly = 48;
    } else if (date.isBefore(WEEK_46)) {
      weekly = 47;
    } else if (date.isBefore(WEEK_44)) {
      weekly = 46;
    } else if (date.isBefore(WEEK_42)) {
      weekly = 44;
    } else {
      weekly = 42;
    }
    LocalTime night = date.isBefore(NIGHT_FROM_19) ? LocalTime.of(21, 0) : LocalTime.of(19, 0);
    BigDecimal sunday;
    if (date.isBefore(SUNDAY_80)) {
      sunday = new BigDecimal("0.75");
    } else if (date.isBefore(SUNDAY_90)) {
      sunday = new BigDecimal("0.80");
    } else if (date.isBefore(SUNDAY_100)) {
      sunday = new BigDecimal("0.90");
    } else {
      sunday = new BigDecimal("1.00");
    }
    return new LaborRules(date, weekly, night, sunday);
  }

  /**
   * Returns the date these rules were looked up for.
   *
   * @return the date
   */
  public LocalDate date() {
    return date;
  }

  /**
   * Returns the maximum ordinary hours per week.
   *
   * @return 48, 47, 46, 44 or 42
   */
  public int maxWeeklyHours() {
    return maxWeeklyHours;
  }

  /**
   * Returns the monthly hours used to turn a monthly salary into an hourly rate: weekly hours / 6 ×
   * 30.
   *
   * @return 240, 235, 230, 220 or 210
   */
  public int monthlyHoursDivisor() {
    return maxWeeklyHours * 5;
  }

  /**
   * Returns when night work starts.
   *
   * @return 21:00 or 19:00
   */
  public LocalTime nightStart() {
    return nightStart;
  }

  /**
   * Returns the surcharge for work on Sundays and public holidays.
   *
   * @return 0.75, 0.80, 0.90 or 1.00
   */
  public BigDecimal sundayHolidaySurcharge() {
    return sundayHolidaySurcharge;
  }

  /**
   * Tells whether a time of day is night work under these rules.
   *
   * @param time the time of day
   * @return true from {@link #nightStart()} until 06:00
   */
  public boolean isNight(LocalTime time) {
    return !time.isBefore(nightStart) || time.isBefore(NIGHT_END);
  }

  /**
   * Returns the ordinary hourly rate of a monthly salary: salary / {@link #monthlyHoursDivisor()}.
   *
   * <p>Do not include the transport allowance ("auxilio de transporte") in the salary.
   *
   * @param monthlySalary the monthly salary
   * @return the hourly rate, not rounded (precision of 16 digits)
   */
  public BigDecimal hourlyRate(BigDecimal monthlySalary) {
    Objects.requireNonNull(monthlySalary, "monthlySalary");
    return monthlySalary.divide(BigDecimal.valueOf(monthlyHoursDivisor()), MathContext.DECIMAL64);
  }

  @Override
  public String toString() {
    return "LaborRules[" + date + ": " + maxWeeklyHours + " h/week, night from " + nightStart
        + ", Sunday/holiday +" + sundayHolidaySurcharge + "]";
  }
}
