package io.github.cristianamad0.recargos;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A stretch of work of a single {@link HourType}, inside one calendar day and under one set of
 * rules.
 *
 * @param start first minute of the stretch
 * @param end end of the stretch (exclusive)
 * @param type the kind of hour
 */
public record WorkSegment(LocalDateTime start, LocalDateTime end, HourType type) {

  /**
   * Creates a segment.
   *
   * @param start first minute of the stretch
   * @param end end of the stretch (exclusive); after {@code start}
   * @param type the kind of hour
   */
  public WorkSegment {
    Objects.requireNonNull(start, "start");
    Objects.requireNonNull(end, "end");
    Objects.requireNonNull(type, "type");
    if (!end.isAfter(start)) {
      throw new IllegalArgumentException("end must be after start");
    }
  }

  /**
   * Returns the length of the segment.
   *
   * @return the duration
   */
  public Duration duration() {
    return Duration.between(start, end);
  }

  /**
   * Returns the rules in force for this segment.
   *
   * @return the rules of the segment's date
   */
  public LaborRules rules() {
    return LaborRules.on(start.toLocalDate());
  }
}
