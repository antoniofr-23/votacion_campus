package votacion;

import java.util.*;

public class PruebasPresupuesto {

    public static void main(String[] args) {

        // Perfil y costes de la tabla 5 de la memoria
        Map<String, Integer> costes = Map.of(
                "biblioteca", 40,
                "sala_estudio", 15,
                "bicicletas", 20);

        List<String> desempate = List.of(
                "biblioteca", "sala_estudio", "bicicletas");

        Map<String, List<String>> papeletas = Map.of(
                "votante1", List.of("biblioteca", "sala_estudio"),
                "votante2", List.of("biblioteca", "sala_estudio"),
                "votante3", List.of("biblioteca", "sala_estudio"),
                "votante4", List.of("bicicletas"),
                "votante5", List.of("bicicletas"));

        List<String> financiados = ReglasPresupuestarias.calcularVoraz(
                papeletas, costes, 60, desempate);

        comprobar(financiados.equals(List.of("biblioteca", "sala_estudio")),
                "Voraz: selección de la tabla 5");

        int gasto = financiados.stream().mapToInt(costes::get).sum();

        comprobar(gasto == 55, "Voraz: gasto de 55 unidades");

        // Biblioteca no cabe, pero los otros proyectos sí
        comprobar(ReglasPresupuestarias.calcularVoraz(
                papeletas, costes, 35, desempate)
                .equals(List.of("sala_estudio", "bicicletas")),
                "Voraz: continuar tras un proyecto no financiable");

        // Al cambiar tau se altera el desempate entre los dos más apoyados
        comprobar(ReglasPresupuestarias.calcularVoraz(
                papeletas, costes, 40,
                List.of("sala_estudio", "biblioteca", "bicicletas"))
                .equals(List.of("sala_estudio", "bicicletas")),
                "Voraz: desempate tau");

        // La regla voraz también financia proyectos sin apoyos si caben
        comprobar(ReglasPresupuestarias.calcularVoraz(
                Map.of("votante1", List.of()), costes, 20, desempate)
                .equals(List.of("sala_estudio")),
                "Voraz: proyectos sin apoyos");

        // Ningún proyecto cabe en un presupuesto de una unidad
        comprobar(ReglasPresupuestarias.calcularVoraz(
                papeletas, costes, 1, desempate).isEmpty(),
                "Voraz: conjunto vacío factible");

        System.out.println("Todas las pruebas presupuestarias han pasado correctamente.");
    }

    private static void comprobar(boolean condicion, String nombre) {

        if (!condicion) {
            throw new AssertionError("[FAIL] " + nombre);
        }

        System.out.println("[PASS] " + nombre);
    }
}