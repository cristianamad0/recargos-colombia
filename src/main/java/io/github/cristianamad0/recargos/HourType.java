package io.github.cristianamad0.recargos;

import java.math.BigDecimal;

/**
 * The eight kinds of worked hour, by time of day, day of week and whether they are overtime.
 *
 * <p>Surcharges add up when two conditions meet (for example overtime at night on a holiday is 75
 * % + the Sunday/holiday surcharge). Night overtime uses its own 75 % and does not add the 35 %
 * night surcharge.
 */
public enum HourType {

  /** Ordinary daytime hour on a working day: no surcharge. */
  ORDINARY_DAY(false, false, false),

  /** Ordinary night hour on a working day: 35 %. */
  ORDINARY_NIGHT(true, false, false),

  /** Ordinary daytime hour on a Sunday or holiday: the Sunday/holiday surcharge. */
  SUNDAY_HOLIDAY_DAY(false, true, false),

  /** Ordinary night hour on a Sunday or holiday: 35 % + the Sunday/holiday surcharge. */
  SUNDAY_HOLIDAY_NIGHT(true, true, false),

  /** Daytime overtime on a working day: 25 %. */
  OVERTIME_DAY(false, false, true),

  /** Night overtime on a working day: 75 %. */
  OVERTIME_NIGHT(true, false, true),

  /** Daytime overtime on a Sunday or holiday: 25 % + the Sunday/holiday surcharge. */
  OVERTIME_SUNDAY_HOLIDAY_DAY(false, true, true),

  /** Night overtime on a Sunday or holiday: 75 % + the Sunday/holiday surcharge. */
  OVERTIME_SUNDAY_HOLIDAY_NIGHT(true, true, true);

  private final boolean night;
  private final boolean sundayOrHoliday;
  private final boolean overtime;

  HourType(boolean night, boolean sundayOrHoliday, boolean overtime) {
    this.night = night;
    this.sundayOrHoliday = sundayOrHoliday;
    this.overtime = overtime;
  }

  /**
   * Finds the type for a combination of conditions.
   *
   * @param night whether the hour is night work
   * @param sundayOrHoliday whether it is on a Sunday or public holiday
   * @param overtime whether it is beyond the ordinary working time
   * @return the matching type
   */
  public static HourType of(boolean night, boolean sundayOrHoliday, boolean overtime) {
    for (HourType type : values()) {
      if (type.night == night && type.sundayOrHoliday == sundayOrHoliday && type.overtime == overtime) {
        return type;
      }
    }
    throw new AssertionError("unreachable");
  }

  /**
   * Tells whether the hour is night work.
   *
   * @return true for night hours
   */
  public boolean isNight() {
    return night;
  }

  /**
   * Tells whether the hour is on a Sunday or public holiday.
   *
   * @return true for Sunday or holiday hours
   */
  public boolean isSundayOrHoliday() {
    return sundayOrHoliday;
  }

  /**
   * Tells whether the hour is overtime.
   *
   * @return true for overtime
   */
  public boolean isOvertime() {
    return overtime;
  }

  /**
   * Returns the surcharge of this type of hour under some rules, as a fraction of the hourly rate.
   *
   * @param rules the rules in force
   * @return for example 0.35, 1.15 or 1.65
   */
  public BigDecimal surcharge(LaborRules rules) {
    BigDecimal base;
    if (overtime) {
      base = night ? LaborRules.NIGHT_OVERTIME_SURCHARGE : LaborRules.DAY_OVERTIME_SURCHARGE;
    } else {
      base = night ? LaborRules.NIGHT_SURCHARGE : BigDecimal.ZERO;
    }
    return sundayOrHoliday ? base.add(rules.sundayHolidaySurcharge()) : base;
  }
}
