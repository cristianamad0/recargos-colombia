package io.github.cristianamad0.recargos;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * A continuous period of work, in Colombian local time. Leave breaks out by splitting a shift into
 * several periods.
 *
 * @param start when work starts
 * @param end when work stops (exclusive); after {@code start}
 */
public record WorkPeriod(LocalDateTime start, LocalDateTime end) {

  /**
   * Creates a period.
   *
   * @param start when work starts
   * @param end when work stops; after {@code start}
   */
  public WorkPeriod {
    Objects.requireNonNull(start, "start");
    Objects.requireNonNull(end, "end");
    if (!end.isAfter(start)) {
      throw new IllegalArgumentException("end must be after start");
    }
  }
}
