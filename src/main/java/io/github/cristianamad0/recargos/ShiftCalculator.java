package io.github.cristianamad0.recargos;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * Splits shifts into kinds of hour and prices them with the rules in force on each day.
 *
 * <p>Each worked minute is classified by three things:
 *
 * <ul>
 *   <li><b>Night or day</b>, using the night start of that date (21:00 or 19:00) until 06:00.
 *   <li><b>Sunday or holiday</b>, by the calendar day the minute falls on. Sundays always count;
 *       public holidays come from the predicate you pass, for example {@code
 *       ColombianHolidays::isHoliday} from festivos-colombia.
 *   <li><b>Ordinary or overtime</b>: you say how much of the shift is ordinary time; the rest, in
 *       chronological order, is overtime. How much is ordinary depends on the agreed schedule, so
 *       the library does not guess it.
 * </ul>
 *
 * <pre>{@code
 * ShiftCalculator calc = new ShiftCalculator(ColombianHolidays::isHoliday);
 * List<WorkSegment> segments = calc.classify(
 *     List.of(new WorkPeriod(LocalDateTime.of(2026, 8, 3, 10, 0), LocalDateTime.of(2026, 8, 3, 21, 0))),
 *     Duration.ofHours(8));
 * ShiftPay pay = calc.pay(segments, new BigDecimal("1750905"));
 * pay.additionalPay(); // surcharges on ordinary hours + full pay of overtime
 * }</pre>
 */
public final class ShiftCalculator {

  private final Predicate<LocalDate> isHoliday;

  /**
   * Creates a calculator.
   *
   * @param isHoliday returns true for public holidays; Sundays are added automatically
   */
  public ShiftCalculator(Predicate<LocalDate> isHoliday) {
    this.isHoliday = Objects.requireNonNull(isHoliday, "isHoliday");
  }

  /**
   * Splits work periods into segments of a single kind of hour.
   *
   * @param periods the periods worked; they must not overlap
   * @param ordinaryTime how much of the work counts as ordinary time; the rest is overtime
   * @return the segments in chronological order
   * @throws IllegalArgumentException if periods overlap, the ordinary time is negative or a date is
   *     not supported by {@link LaborRules}
   */
  public List<WorkSegment> classify(List<WorkPeriod> periods, Duration ordinaryTime) {
    Objects.requireNonNull(periods, "periods");
    Objects.requireNonNull(ordinaryTime, "ordinaryTime");
    if (ordinaryTime.isNegative()) {
      throw new IllegalArgumentException("ordinaryTime must not be negative");
    }
    List<WorkPeriod> sorted = new ArrayList<>(periods);
    sorted.sort(Comparator.comparing(WorkPeriod::start));
    for (int i = 1; i < sorted.size(); i++) {
      if (sorted.get(i).start().isBefore(sorted.get(i - 1).end())) {
        throw new IllegalArgumentException("Work periods overlap");
      }
    }

    List<WorkSegment> segments = new ArrayList<>();
    Duration ordinaryLeft = ordinaryTime;
    for (WorkPeriod period : sorted) {
      List<LocalDateTime> cuts = cutPoints(period);
      for (int i = 0; i + 1 < cuts.size(); i++) {
        LocalDateTime from = cuts.get(i);
        LocalDateTime to = cuts.get(i + 1);
        LaborRules rules = LaborRules.on(from.toLocalDate());
        boolean night = rules.isNight(from.toLocalTime());
        boolean sunday = isSundayOrHoliday(from.toLocalDate());

        Duration length = Duration.between(from, to);
        if (ordinaryLeft.compareTo(length) >= 0) {
          segments.add(new WorkSegment(from, to, HourType.of(night, sunday, false)));
          ordinaryLeft = ordinaryLeft.minus(length);
        } else if (ordinaryLeft.isZero()) {
          segments.add(new WorkSegment(from, to, HourType.of(night, sunday, true)));
        } else {
          LocalDateTime split = from.plus(ordinaryLeft);
          segments.add(new WorkSegment(from, split, HourType.of(night, sunday, false)));
          segments.add(new WorkSegment(split, to, HourType.of(night, sunday, true)));
          ordinaryLeft = Duration.ZERO;
        }
      }
    }
    return List.copyOf(segments);
  }

  /**
   * Splits a single continuous period.
   *
   * @param start when work starts
   * @param end when work stops
   * @param ordinaryTime how much of the work counts as ordinary time
   * @return the segments in chronological order
   */
  public List<WorkSegment> classify(LocalDateTime start, LocalDateTime end, Duration ordinaryTime) {
    return classify(List.of(new WorkPeriod(start, end)), ordinaryTime);
  }

  /**
   * Prices classified segments for a monthly salary. Each segment uses the hourly rate and
   * surcharges in force on its own date.
   *
   * @param segments segments from {@link #classify}
   * @param monthlySalary the monthly salary, without transport allowance
   * @return the amounts, rounded to two decimals
   */
  public ShiftPay pay(List<WorkSegment> segments, BigDecimal monthlySalary) {
    return ShiftPay.of(segments, monthlySalary);
  }

  /**
   * Tells whether a date is a Sunday or a public holiday for this calculator.
   *
   * @param date the date
   * @return true for Sundays and holidays
   */
  public boolean isSundayOrHoliday(LocalDate date) {
    return date.getDayOfWeek() == DayOfWeek.SUNDAY || isHoliday.test(date);
  }

  /** Start, end and every midnight, 06:00 and night start strictly inside the period. */
  private static List<LocalDateTime> cutPoints(WorkPeriod period) {
    TreeSet<LocalDateTime> cuts = new TreeSet<>();
    cuts.add(period.start());
    cuts.add(period.end());
    for (LocalDate day = period.start().toLocalDate();
        !day.isAfter(period.end().toLocalDate());
        day = day.plusDays(1)) {
      LaborRules rules = LaborRules.on(day);
      for (LocalDateTime point :
          List.of(
              day.atStartOfDay(),
              day.atTime(LaborRules.NIGHT_END),
              day.atTime(rules.nightStart()))) {
        if (point.isAfter(period.start()) && point.isBefore(period.end())) {
          cuts.add(point);
        }
      }
    }
    return new ArrayList<>(cuts);
  }
}
