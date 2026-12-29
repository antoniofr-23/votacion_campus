package votacion;

import java.util.*;

public class PruebasMetricas {

    public static void main(String[] args) {

        List<String> proyectos = List.of("a", "b", "c");

        // Perfil electoral de la tabla 1
        Map<String, List<String>> preferencias = Map.of(
                "v1", List.of("a", "b", "c"),
                "v2", List.of("a", "b", "c"),
                "v3", List.of("b", "c", "a"),
                "v4", List.of("b", "c", "a"),
                "v5", List.of("c", "b", "a"));

        // Utilidades fijas para conocer los resultados esperados
        Map<String, Map<String, Double>> utilidades = Map.of(
                "v1", Map.of("a", 1.0, "b", 0.5, "c", 0.0),
                "v2", Map.of("a", 1.0, "b", 0.5, "c", 0.0),
                "v3", Map.of("b", 1.0, "c", 0.5, "a", 0.0),
                "v4", Map.of("b", 1.0, "c", 0.5, "a", 0.0),
                "v5", Map.of("c", 1.0, "b", 0.5, "a", 0.0));

        var biblioteca = MetricasElectorales.calcularPrioridad(
                "a", preferencias, utilidades, proyectos);

        var bicicletas = MetricasElectorales.calcularPrioridad(
                "b", preferencias, utilidades, proyectos);

        comprobar(iguales(biblioteca.bordaNormalizada(), 0.4),
                "Borda normalizada: biblioteca");

        comprobar(iguales(bicicletas.bordaNormalizada(), 0.7),
                "Borda normalizada: bicicletas");

        comprobar(iguales(biblioteca.bienestar(), 2.0),
                "Bienestar: biblioteca");

        comprobar(iguales(bicicletas.bienestar(), 3.5),
                "Bienestar: bicicletas");

        comprobar(iguales(bicicletas.bienestarMaximo(), 3.5),
                "Bienestar maximo");

        comprobar(iguales(biblioteca.distorsion(), 1.75),
                "Distorsion: biblioteca");

        comprobar(iguales(bicicletas.distorsion(), 1.0),
                "Distorsion: bienestar optimo");

        comprobar(biblioteca.condorcet()
                == AxiomasElectorales.Resultado.INCUMPLE,
                "Condorcet: biblioteca");

        comprobar(bicicletas.condorcet()
                == AxiomasElectorales.Resultado.CUMPLE,
                "Condorcet: bicicletas");

        var sinBienestar = MetricasElectorales.calcularPrioridad(
                "b",
                Map.of("v1", List.of("a", "b")),
                Map.of("v1", Map.of("a", 1.0, "b", 0.0)),
                List.of("a", "b"));

        comprobar(Double.isInfinite(sinBienestar.distorsion()),
                "Distorsion: denominador cero");

        // Generacion reproducible de utilidades
        var utilidades1 = MetricasElectorales.generarUtilidades(
                proyectos, new Random(42));

        var utilidades2 = MetricasElectorales.generarUtilidades(
                proyectos, new Random(42));

        comprobar(utilidades1.equals(utilidades2),
                "Utilidades: reproducibilidad");

        comprobar(iguales(utilidades1.get("a"), 1.0)
                && iguales(utilidades1.get("c"), 0.0)
                && utilidades1.get("b") > 0
                && utilidades1.get("b") < 1,
                "Utilidades: normalizacion y orden");

        // Escenario presupuestario de la tabla 5
        Map<String, Integer> costes = Map.of(
                "biblioteca", 40,
                "sala_estudio", 15,
                "bicicletas", 20);

        Map<String, List<String>> aprobaciones = Map.of(
                "v1", List.of("biblioteca", "sala_estudio"),
                "v2", List.of("biblioteca", "sala_estudio"),
                "v3", List.of("biblioteca", "sala_estudio"),
                "v4", List.of("bicicletas"),
                "v5", List.of("bicicletas"));

        var voraz = MetricasElectorales.calcularPresupuesto(
                aprobaciones, costes, 60,
                List.of("biblioteca", "sala_estudio"));

        var mes = MetricasElectorales.calcularPresupuesto(
                aprobaciones, costes, 60,
                List.of("sala_estudio", "bicicletas"));

        comprobar(iguales(voraz.satisfaccionMedia(), 1.2),
                "Presupuesto: satisfaccion media voraz");

        comprobar(iguales(mes.satisfaccionMedia(), 1.0),
                "Presupuesto: satisfaccion media MES");

        comprobar(iguales(voraz.porcentajeSinCobertura(), 40.0),
                "Presupuesto: cobertura voraz");

        comprobar(iguales(mes.porcentajeSinCobertura(), 0.0),
                "Presupuesto: cobertura MES");

        comprobar(iguales(voraz.fraccionGastada(), 55.0 / 60),
                "Presupuesto: fraccion gastada voraz");

        comprobar(iguales(mes.fraccionGastada(), 35.0 / 60),
                "Presupuesto: fraccion gastada MES");

        comprobar(voraz.exhaustiva() && mes.exhaustiva(),
                "Presupuesto: exhaustividad tabla 5");

        comprobar(!MetricasElectorales.calcularPresupuesto(
                aprobaciones, costes, 60, List.of()).exhaustiva(),
                "Presupuesto: seleccion no exhaustiva");

        comprobar(voraz.satisfaccionIndividual().get("v4") == 0
                && mes.satisfaccionIndividual().get("v4") == 1,
                "Presupuesto: satisfaccion individual");

        // Desviacion beneficiosa del quinto votante
        var estrategia = MetricasElectorales.calcularEstrategia(
                preferencias.get("v5"), utilidades.get("v5"),
                List.of("c"), List.of("b"), "a", "b", false);

        comprobar(estrategia.cambioPapeleta() && estrategia.cambioGanador(),
                "Estrategia: cambio de papeleta y ganador");

        comprobar(estrategia.mejoraOrdinal() == 1,
                "Estrategia: mejora ordinal");

        comprobar(iguales(estrategia.variacionUtilidad(), 0.5),
                "Estrategia: variacion de utilidad");

        comprobar(estrategia.amenazaReal() && estrategia.bloqueo(),
                "Estrategia: bloqueo defensivo");

        var innecesaria = MetricasElectorales.calcularEstrategia(
                preferencias.get("v5"), utilidades.get("v5"),
                List.of("c"), List.of("b"), "a", "a", false);

        comprobar(innecesaria.cambioInnecesario() && !innecesaria.bloqueo(),
                "Estrategia: cambio innecesario");

        var perjudicial = MetricasElectorales.calcularEstrategia(
                preferencias.get("v5"), utilidades.get("v5"),
                List.of("c"), List.of("b"), "c", "a", false);

        comprobar(perjudicial.cambioPerjudicial()
                && perjudicial.mejoraOrdinal() == -2,
                "Estrategia: cambio perjudicial");

        var mismoConjunto = MetricasElectorales.calcularEstrategia(
                preferencias.get("v5"), utilidades.get("v5"),
                List.of("b", "c"), List.of("c", "b"), "b", "b", true);

        comprobar(!mismoConjunto.cambioPapeleta(),
                "Estrategia: orden indiferente en aprobacion");

        System.out.println("Todas las pruebas de metricas han pasado correctamente.");
    }

    private static boolean iguales(double a, double b) {

        return Math.abs(a - b) < 1e-9;
    }

    private static void comprobar(boolean condicion, String nombre) {

        if (!condicion) {
            throw new AssertionError("[FAIL] " + nombre);
        }

        System.out.println("[PASS] " + nombre);
    }
}