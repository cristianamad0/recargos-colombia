package io.github.cristianamad0.recargos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de propiedades: cada regla se revisa con miles de turnos generados al azar (de 2023 a
 * 2028, de día, de noche, cruzando la medianoche y con horas extra), con una semilla fija para que
 * cualquier falla se pueda repetir.
 */
class PropiedadesTest {

  private static final long SEMILLA = 20261218L;
  private static final int CASOS = 5_000;

  /** Un calendario de festivos inventado: el día 1 de cada mes. */
  private static final Predicate<LocalDate> FESTIVO = fecha -> fecha.getDayOfMonth() == 1;
  private static final ShiftCalculator CALCULADORA = new ShiftCalculator(FESTIVO);

  private static LocalDateTime inicio(SplittableRandom azar) {
    return LocalDate.of(2023, 1, 1)
        .plusDays(azar.nextInt(6 * 365))
        .atStartOfDay()
        .plusMinutes(azar.nextInt(24 * 60));
  }

  @Test
  void losTramosCubrenElTurnoCompletoSinHuecosNiCruces() {
    SplittableRandom azar = new SplittableRandom(SEMILLA);
    for (int i = 0; i < CASOS; i++) {
      LocalDateTime desde = inicio(azar);
      LocalDateTime hasta = desde.plusMinutes(azar.nextInt(1, 30 * 60));
      Duration ordinario = Duration.ofMinutes(azar.nextInt(0, 12 * 60));
      List<WorkSegment> tramos = CALCULADORA.classify(desde, hasta, ordinario);
      String caso = desde + " a " + hasta + " con " + ordinario;

      assertEquals(desde, tramos.get(0).start(), caso);
      assertEquals(hasta, tramos.get(tramos.size() - 1).end(), caso);
      Duration ordinarias = Duration.ZERO;
      for (int t = 0; t < tramos.size(); t++) {
        WorkSegment tramo = tramos.get(t);
        assertTrue(tramo.start().isBefore(tramo.end()), caso);
        if (t > 0) {
          assertEquals(tramos.get(t - 1).end(), tramo.start(), caso);
        }
        assertEquals(tramo.start().toLocalDate(), tramo.end().minusNanos(1).toLocalDate(), () -> "cruza la medianoche: " + caso);
        if (!tramo.type().isOvertime()) {
          ordinarias = ordinarias.plus(tramo.duration());
        }
      }
      Duration total = Duration.between(desde, hasta);
      Duration esperadas = ordinario.compareTo(total) < 0 ? ordinario : total;
      assertEquals(esperadas, ordinarias, () -> "horas ordinarias de " + caso);
    }
  }

  @Test
  void cadaMinutoTieneElTipoQueDiceLaLey() {
    SplittableRandom azar = new SplittableRandom(SEMILLA + 1);
    for (int i = 0; i < CASOS; i++) {
      LocalDateTime desde = inicio(azar);
      LocalDateTime hasta = desde.plusMinutes(azar.nextInt(1, 30 * 60));
      Duration ordinario = Duration.ofMinutes(azar.nextInt(0, 12 * 60));
      List<WorkSegment> tramos = CALCULADORA.classify(desde, hasta, ordinario);
      for (int m = 0; m < 20; m++) {
        LocalDateTime minuto = desde.plusMinutes(azar.nextLong(Duration.between(desde, hasta).toMinutes()));
        LocalDate dia = minuto.toLocalDate();
        boolean noche = !minuto.toLocalTime().isBefore(LaborRules.on(dia).nightStart())
            || minuto.toLocalTime().getHour() < 6;
        boolean dominical = dia.getDayOfWeek() == DayOfWeek.SUNDAY || FESTIVO.test(dia);
        boolean extra = Duration.between(desde, minuto).compareTo(ordinario) >= 0;
        HourType esperado = HourType.of(noche, dominical, extra);
        WorkSegment tramo = tramos.stream()
            .filter(s -> !minuto.isBefore(s.start()) && minuto.isBefore(s.end()))
            .findFirst()
            .orElseThrow();
        assertEquals(esperado, tramo.type(), () -> minuto + " en el turno " + desde + " a " + hasta + " con " + ordinario);
      }
    }
  }

  @Test
  void elPagoSumaSusPartesYCreceConElSalario() {
    SplittableRandom azar = new SplittableRandom(SEMILLA + 2);
    BigDecimal centavo = new BigDecimal("0.01");
    for (int i = 0; i < CASOS; i++) {
      LocalDateTime desde = inicio(azar);
      LocalDateTime hasta = desde.plusMinutes(azar.nextInt(1, 30 * 60));
      List<WorkSegment> tramos = CALCULADORA.classify(desde, hasta, Duration.ofMinutes(azar.nextInt(0, 12 * 60)));
      BigDecimal salario = BigDecimal.valueOf(azar.nextLong(1_000_000, 20_000_000));
      ShiftPay pago = CALCULADORA.pay(tramos, salario);
      String caso = desde + " a " + hasta + " con salario " + salario;

      BigDecimal suma = pago.surchargeOnOrdinaryHours().add(pago.overtimePay());
      assertTrue(suma.subtract(pago.additionalPay()).abs().compareTo(centavo) <= 0, () -> "recargos + extras = adicional en " + caso);
      Duration horas = Duration.ZERO;
      for (HourType tipo : HourType.values()) {
        horas = horas.plus(pago.hoursOf(tipo));
      }
      assertEquals(Duration.between(desde, hasta), horas, caso);
      assertTrue(pago.valueOfAllHours().compareTo(pago.additionalPay()) >= 0, caso);

      ShiftPay mayor = CALCULADORA.pay(tramos, salario.add(BigDecimal.valueOf(100_000)));
      assertTrue(mayor.valueOfAllHours().compareTo(pago.valueOfAllHours()) >= 0, () -> "más salario, más pago en " + caso);
    }
  }
}
