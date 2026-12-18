# recargos-colombia

[![CI](https://github.com/cristianamad0/recargos-colombia/actions/workflows/ci.yml/badge.svg)](https://github.com/cristianamad0/recargos-colombia/actions/workflows/ci.yml) [![Maven Central](https://img.shields.io/maven-central/v/io.github.cristianamad0/recargos-colombia)](https://central.sonatype.com/artifact/io.github.cristianamad0/recargos-colombia) [![Javadoc](https://www.javadoc.io/badge/io.github.cristianamad0/recargos-colombia.svg)](https://www.javadoc.io/doc/io.github.cristianamad0/recargos-colombia) [![OpenSSF Best Practices](https://www.bestpractices.dev/projects/18331/badge)](https://www.bestpractices.dev/projects/18331)

Recargos nocturnos, dominicales y festivos y horas extra de Colombia, **con la regla vigente en cada fecha**. Java 17+, **sin dependencias**.

La ley cambió varias veces en poco tiempo y es fácil liquidar con la tabla equivocada. Esta librería aplica la regla del día exacto en que se trabajó:

| Desde | Jornada máxima | Divisor hora | Jornada nocturna | Recargo dominical/festivo |
| --- | --- | --- | --- | --- |
| 1 ene 2023 | 48 h | 240 | 9 p. m. – 6 a. m. | 75 % |
| 15 jul 2023 | 47 h | 235 | 9 p. m. – 6 a. m. | 75 % |
| 15 jul 2024 | 46 h | 230 | 9 p. m. – 6 a. m. | 75 % |
| 1 jul 2025 | 46 h | 230 | 9 p. m. – 6 a. m. | 80 % |
| 15 jul 2025 | 44 h | 220 | 9 p. m. – 6 a. m. | 80 % |
| 25 dic 2025 | 44 h | 220 | **7 p. m.** – 6 a. m. | 80 % |
| 1 jul 2026 | 44 h | 220 | 7 p. m. – 6 a. m. | 90 % |
| 15 jul 2026 | 42 h | 210 | 7 p. m. – 6 a. m. | 90 % |
| 1 jul 2027 | 42 h | 210 | 7 p. m. – 6 a. m. | **100 %** |

Fuentes: Ley 2101 de 2021 (jornada) y Ley 2466 de 2025 (nocturna y dominical). Siempre: nocturno 35 %, extra diurna 25 %, extra nocturna 75 % (art. 168 CST). Cuando coinciden dos condiciones, los recargos se suman, excepto la extra nocturna, que no acumula el 35 %.

## Instalación

```xml
<dependency>
  <groupId>io.github.cristianamad0</groupId>
  <artifactId>recargos-colombia</artifactId>
  <version>0.1.0</version>
</dependency>
```

Gradle: `implementation("io.github.cristianamad0:recargos-colombia:0.1.0")`

## Uso

```java
// Los festivos los pones tú; con festivos-colombia es una línea. Los domingos se detectan solos.
ShiftCalculator calc = new ShiftCalculator(ColombianHolidays::isHoliday);

// Lunes 3 de agosto de 2026, de 10 a. m. a 9 p. m., con 8 horas ordinarias
List<WorkSegment> tramos = calc.classify(
    LocalDateTime.of(2026, 8, 3, 10, 0), LocalDateTime.of(2026, 8, 3, 21, 0), Duration.ofHours(8));
// 10:00-18:00 ORDINARY_DAY, 18:00-19:00 OVERTIME_DAY, 19:00-21:00 OVERTIME_NIGHT

ShiftPay pago = calc.pay(tramos, new BigDecimal("1750905"));
pago.additionalPay();    // lo que se suma al salario: 39603.80
pago.valueOfAllHours();  // todas las horas a su valor completo: 106304.95

// Turno con descanso: varios periodos
calc.classify(List.of(
    new WorkPeriod(LocalDateTime.of(2026, 8, 2, 13, 0), LocalDateTime.of(2026, 8, 2, 17, 0)),
    new WorkPeriod(LocalDateTime.of(2026, 8, 2, 18, 0), LocalDateTime.of(2026, 8, 2, 22, 0))),
    Duration.ofHours(8));

// Parámetros de una fecha
LaborRules reglas = LaborRules.on(LocalDate.of(2027, 7, 1));
reglas.sundayHolidaySurcharge();               // 1.00
reglas.hourlyRate(new BigDecimal("1750905"));   // 8337.64...
MinimumWage.monthly(2026);                      // Optional[1750905]
```

## Cómo calcula

- **Valor hora:** salario mensual (sin auxilio de transporte) ÷ divisor de la fecha.
- **Horas ordinarias:** el salario ya las paga, así que solo se suma su recargo (nocturno, dominical o ambos).
- **Horas extra:** se pagan completas, la hora más su recargo.
- **Cuántas horas son ordinarias** lo decides tú (parámetro `ordinaryTime`), porque depende del horario pactado: jornada flexible, turnos, días de descanso. Lo que sobra, en orden cronológico, es extra.
- Cada minuto usa la regla de su propia fecha. Un turno que cruza la medianoche hacia un domingo o hacia el 1 de julio se liquida en dos partes.
- Los totales se redondean a dos decimales; redondea a pesos según tu política de nómina.

> Esta librería hace cálculos; no es asesoría legal. Revisa los casos especiales (cargos de dirección, confianza y manejo, convenciones colectivas, jornadas especiales) con un profesional.

## Promesas y cómo se comprueban

Solo aparece aquí lo que una prueba o el build revisa. Las pruebas de propiedades generan miles de casos al azar con una semilla fija, así que si una falla, el mensaje trae el caso y se repite igual.

| Promesa | Cómo se comprueba |
| --- | --- |
| Los tramos cubren el turno completo, sin huecos, sin cruces y sin pasar la medianoche | `PropiedadesTest`, en 5.000 turnos al azar entre 2023 y 2028, de hasta 30 horas. |
| Las horas ordinarias son exactamente las pedidas, y el resto son extras | `PropiedadesTest`, en los mismos turnos. |
| Cada minuto tiene el tipo que corresponde: diurno o nocturno según la fecha, dominical o festivo, ordinario o extra | `PropiedadesTest` revisa 20 minutos al azar de cada turno contra una regla escrita aparte en la prueba. |
| Recargos más extras dan el pago adicional, las horas por tipo suman el turno, y más salario nunca da menos pago | `PropiedadesTest`, con salarios al azar (diferencia máxima de un centavo por redondeo). |
| Funciona en Java 17 y 21 | CI compila y corre todas las pruebas en ambas versiones en cada cambio. |
| La cobertura no baja | JaCoCo mide líneas y ramas cubiertas; el build falla si quedan por debajo del piso fijado en `pom.xml`. La cifra de cada ejecución aparece en el resumen del job de CI. |
| Los casos conocidos dan el resultado esperado | 13 pruebas de ejemplo con valores escritos a mano. |

No cubren: las pruebas no revisan convenciones colectivas ni acuerdos de empresa; solo las reglas de ley que describe la sección Cómo calcula.

## Seguridad

[![OpenSSF Scorecard](https://api.scorecard.dev/projects/github.com/cristianamad0/recargos-colombia/badge)](https://scorecard.dev/viewer/?uri=github.com/cristianamad0/recargos-colombia)

Cada semana y en cada cambio a `main`, [OpenSSF Scorecard](https://scorecard.dev) revisa las prácticas de seguridad del repositorio: permisos de los workflows, acciones fijadas, dependencias al día y política de seguridad, entre otras. El detalle queda en la pestaña *Security* de GitHub.

Además, [CodeQL](https://codeql.github.com) revisa el código y los workflows en cada pull request, las acciones están fijadas por SHA y [SECURITY.md](SECURITY.md) explica cómo reportar una vulnerabilidad.

## Contribuir

Mira [CONTRIBUTING.md](CONTRIBUTING.md). Ideas: prestaciones sociales (prima, cesantías, intereses, vacaciones), auxilio de transporte por año, aportes a seguridad social, salario integral.

## Licencia

[MIT](LICENSE)

---

## English

Colombian night, Sunday/holiday and overtime surcharges for Java 17+, with no dependencies. Every worked minute is priced with the rules in force on its own date (weekly hours per Ley 2101 de 2021, night start and Sunday surcharge per Ley 2466 de 2025). Not legal advice.

What is tested: property-based tests over thousands of random inputs (fixed seed, so any failure can be replayed), plus example tests; CI on Java 17 and 21; a JaCoCo line and branch coverage floor that fails the build if coverage drops. Details in the Spanish table above.
