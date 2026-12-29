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

        // Comprobamos IRV con la Tabla 1 y el ciclo de Condorcet
        comprobar("irv", papeletas, proyectos, desempate, "bicicletas");
        comprobar("irv", ciclo, proyectos, desempate, "biblioteca");

        // Perfil de aprobaciones con varios apoyos y una papeleta vacia
        Map<String, List<String>> aprobaciones = Map.of(
                "votante1", List.of("biblioteca", "bicicletas"),
                "votante2", List.of("biblioteca"),
                "votante3", List.of("bicicletas"),
                "votante4", List.of("bicicletas", "deporte"),
                "votante5", List.of()
        );

        comprobar("aprobacion", aprobaciones, proyectos, desempate, "bicicletas");

        // Si nadie aprueba proyectos, se aplica el desempate tau
        Map<String, List<String>> sinAprobaciones = Map.of(
                "votante1", List.of(),
                "votante2", List.of()
        );

        comprobar("aprobacion", sinAprobaciones, proyectos, desempate, "biblioteca");

        // El ganador coincide con la primera opcion del votante1
        comprobar("dictadura", papeletas, proyectos, desempate, "biblioteca");

        // Comprobamos Kemeny con el perfil original, un empate y un ciclo
        comprobar("kemeny", papeletas, proyectos, desempate, "bicicletas");
        comprobar("kemeny", empate, proyectos, desempate, "biblioteca");
        comprobar("kemeny", ciclo, proyectos, desempate, "biblioteca");

        // Comprobamos tambien el orden completo obtenido por Kemeny
        List<String> ordenKemeny = ReglasVotacion.calcularOrdenKemeny(
                papeletas, proyectos, desempate);

        List<String> ordenEsperado = List.of(
                "bicicletas", "deporte", "biblioteca");

        if (!ordenEsperado.equals(ordenKemeny)) {
            throw new AssertionError("[FAIL] Orden completo de Kemeny");
        }

        System.out.println("[PASS] Orden completo de Kemeny: " + ordenKemeny);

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