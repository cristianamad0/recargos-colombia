/**
 * Colombian night, Sunday/holiday and overtime surcharges, with the rules in force on each date
 * (Ley 2101 de 2021 and Ley 2466 de 2025).
 *
 * <ul>
 *   <li>{@link io.github.cristianamad0.recargos.LaborRules}: weekly hours, hourly-rate divisor,
 *       night start and Sunday/holiday surcharge on a date.
 *   <li>{@link io.github.cristianamad0.recargos.ShiftCalculator}: splits shifts into kinds of hour
 *       and prices them.
 *   <li>{@link io.github.cristianamad0.recargos.HourType}: the eight kinds of hour and their
 *       surcharges.
 * </ul>
 *
 * <p>This library computes amounts; it is not legal advice. Check special cases (management roles,
 * flexible schedules, collective agreements) with a labor professional.
 */
package io.github.cristianamad0.recargos;
