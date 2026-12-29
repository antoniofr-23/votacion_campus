package votacion;

import java.util.*;

public class PruebasReglas {

    public static void main(String[] args) {

        List<String> proyectos = List.of(
                "biblioteca", "bicicletas", "deporte");

        List<String> desempate = List.of(
                "biblioteca", "bicicletas", "deporte");

        // Perfil de preferencias de la Tabla 1 de la memoria
        Map<String, List<String>> papeletas = Map.of(
                "votante1", List.of("biblioteca", "bicicletas", "deporte"),
                "votante2", List.of("biblioteca", "bicicletas", "deporte"),
                "votante3", List.of("bicicletas", "deporte", "biblioteca"),
                "votante4", List.of("bicicletas", "deporte", "biblioteca"),
                "votante5", List.of("deporte", "bicicletas", "biblioteca")
        );

        // Comprobamos los resultados conocidos de la Tabla 1
        comprobar("pluralidad", papeletas, proyectos, desempate, "biblioteca");
        comprobar("borda", papeletas, proyectos, desempate, "bicicletas");
        comprobar("copeland", papeletas, proyectos, desempate, "bicicletas");

        // Perfil con empate en las puntuaciones de Borda y Copeland
        Map<String, List<String>> empate = Map.of(
                "votante1", List.of("biblioteca", "bicicletas", "deporte"),
                "votante2", List.of("deporte", "bicicletas", "biblioteca")
        );

        comprobar("borda", empate, proyectos, desempate, "biblioteca");
        comprobar("copeland", empate, proyectos, desempate, "biblioteca");

        // Ciclo de Condorcet de la Tabla 2 de la memoria
        Map<String, List<String>> ciclo = Map.of(
                "votante1", List.of("biblioteca", "bicicletas", "deporte"),
                "votante2", List.of("bicicletas", "deporte", "biblioteca"),
                "votante3", List.of("deporte", "biblioteca", "bicicletas")
        );

        comprobar("copeland", ciclo, proyectos, desempate, "biblioteca");

        System.out.println("Todas las pruebas han pasado correctamente.");
    }

    // Metodo auxiliar para comparar el resultado obtenido con el esperado
    private static void comprobar(
            String regla,
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            List<String> desempate,
            String esperado) {

        String obtenido = ReglasVotacion.calcularGanador(
                regla, papeletas, proyectos, desempate);

        if (!esperado.equals(obtenido)) {
            throw new AssertionError(
                    "[FAIL] " + regla
                    + ": esperado=" + esperado
                    + ", obtenido=" + obtenido);
        }

        System.out.println("[PASS] " + regla + ": gana " + obtenido);
    }
}