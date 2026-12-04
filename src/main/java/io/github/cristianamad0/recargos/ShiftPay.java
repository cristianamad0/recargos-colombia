package io.github.cristianamad0.recargos;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * What a set of worked segments costs, for a monthly salary.
 *
 * <p>Ordinary hours are already paid by the monthly salary, so they only add their surcharge.
 * Overtime is not part of the salary, so it is paid in full: the hour plus its surcharge.
 *
 * @param hours time worked per kind of hour
 * @param surchargeOnOrdinaryHours surcharges of ordinary night, Sunday and holiday hours
 * @param overtimePay full pay of overtime hours (hour + surcharge)
 * @param additionalPay what to add to the monthly salary: {@code surchargeOnOrdinaryHours +
 *     overtimePay}
 * @param valueOfAllHours every hour at its full value (hour + surcharge), useful to cost a shift
 */
public record ShiftPay(
    Map<HourType, Duration> hours,
    BigDecimal surchargeOnOrdinaryHours,
    BigDecimal overtimePay,
    BigDecimal additionalPay,
    BigDecimal valueOfAllHours) {

  private static final BigDecimal SECONDS_PER_HOUR = BigDecimal.valueOf(3600);

  /**
   * Creates a result.
   *
   * @param hours time worked per kind of hour
   * @param surchargeOnOrdinaryHours surcharges of ordinary hours
   * @param overtimePay full pay of overtime
   * @param additionalPay surcharges plus overtime
   * @param valueOfAllHours every hour at its full value
   */
  public ShiftPay {
    Map<HourType, Duration> copy = new EnumMap<>(HourType.class);
    copy.putAll(Objects.requireNonNull(hours, "hours"));
    hours = Collections.unmodifiableMap(copy);
    Objects.requireNonNull(surchargeOnOrdinaryHours, "surchargeOnOrdinaryHours");
    Objects.requireNonNull(overtimePay, "overtimePay");
    Objects.requireNonNull(additionalPay, "additionalPay");
    Objects.requireNonNull(valueOfAllHours, "valueOfAllHours");
  }

  /**
   * Returns the time worked of one kind.
   *
   * @param type the kind of hour
   * @return the time, zero if none
   */
  public Duration hoursOf(HourType type) {
    return hours.getOrDefault(type, Duration.ZERO);
  }

  static ShiftPay of(List<WorkSegment> segments, BigDecimal monthlySalary) {
    Objects.requireNonNull(segments, "segments");
    Objects.requireNonNull(monthlySalary, "monthlySalary");
    if (monthlySalary.signum() < 0) {
      throw new IllegalArgumentException("monthlySalary must not be negative");
    }
    Map<HourType, Duration> hours = new EnumMap<>(HourType.class);
    BigDecimal surcharges = BigDecimal.ZERO;
    BigDecimal overtime = BigDecimal.ZERO;
    BigDecimal allHours = BigDecimal.ZERO;
    MathContext mc = MathContext.DECIMAL64;
    for (WorkSegment segment : segments) {
      LaborRules rules = segment.rules();
      HourType type = segment.type();
      hours.merge(type, segment.duration(), Duration::plus);
      BigDecimal worked = BigDecimal.valueOf(segment.duration().getSeconds()).divide(SECONDS_PER_HOUR, mc);
      BigDecimal base = rules.hourlyRate(monthlySalary).multiply(worked, mc);
      BigDecimal surcharge = type.surcharge(rules);
      BigDecimal full = base.multiply(BigDecimal.ONE.add(surcharge), mc);
      allHours = allHours.add(full, mc);
      if (type.isOvertime()) {
        overtime = overtime.add(full, mc);
      } else {
        surcharges = surcharges.add(base.multiply(surcharge, mc), mc);
      }
    }
    BigDecimal s = round(surcharges);
    BigDecimal o = round(overtime);
    return new ShiftPay(hours, s, o, round(surcharges.add(overtime, mc)), round(allHours));
  }

  private static BigDecimal round(BigDecimal value) {
    return value.setScale(2, RoundingMode.HALF_UP);
  }
}
