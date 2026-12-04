package io.github.cristianamad0.recargos;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

/**
 * The legal monthly minimum wage of Colombia (SMMLV) by year, as decreed by the government.
 *
 * <p>Only years already decreed are included; a new version of the library adds each new year.
 */
public final class MinimumWage {

  private static final Map<Integer, BigDecimal> MONTHLY =
      Map.of(
          2023, new BigDecimal("1160000"),
          2024, new BigDecimal("1300000"),
          2025, new BigDecimal("1423500"),
          2026, new BigDecimal("1750905"));

  private MinimumWage() {}

  /**
   * Returns the monthly minimum wage of a year.
   *
   * @param year the year
   * @return the amount in pesos, or empty if this version does not know that year
   */
  public static Optional<BigDecimal> monthly(int year) {
    return Optional.ofNullable(MONTHLY.get(year));
  }
}
