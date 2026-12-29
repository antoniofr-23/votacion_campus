package votacion;

import java.util.*;

public class PruebasEstrategias {

    public static void main(String[] args) {

        List<String> proyectos = List.of(
                "biblioteca", "bicicletas", "deporte");

        List<String> preferencia = List.of(
                "deporte", "bicicletas", "biblioteca");

        long semilla = 42;

        // Pluralidad: una candidata por proyecto y la sincera primero
        List<List<String>> pluralidad = EstrategiasVotacion.generarCandidatas(
                "pluralidad", proyectos, proyectos,
                List.of("deporte"), semilla, 1000);

        comprobar(pluralidad.equals(List.of(
                List.of("deporte"), List.of("biblioteca"),
                List.of("bicicletas"))), "Candidatas de pluralidad");

        // Las reglas ordinales admiten las 3! permutaciones posibles
        for (String regla : List.of("borda", "copeland", "kemeny", "irv")) {

            List<List<String>> candidatas = EstrategiasVotacion.generarCandidatas(
                    regla, proyectos, proyectos, preferencia, semilla, 1000);

            comprobar(candidatas.size() == 6
                    && new HashSet<>(candidatas).size() == 6
                    && candidatas.get(0).equals(preferencia)
                    && candidatas.stream().allMatch(p -> p.size() == 3
                        && new HashSet<>(p).equals(new HashSet<>(proyectos))),
                    "Permutaciones de " + regla);
        }

        // Aprobacion: 2^3 subconjuntos, incluida la papeleta vacia
        List<List<String>> aprobacion = EstrategiasVotacion.generarCandidatas(
                "aprobacion", proyectos, proyectos,
                List.of("biblioteca"), semilla, 1000);

        comprobar(aprobacion.size() == 8
                && new HashSet<>(aprobacion).size() == 8
                && aprobacion.contains(List.of())
                && aprobacion.contains(proyectos)
                && aprobacion.get(0).equals(List.of("biblioteca"))
                && aprobacion.stream().allMatch(p -> proyectos.containsAll(p)
                    && new HashSet<>(p).size() == p.size()),
                "Subconjuntos de aprobacion");

        // La dictadura solo se utiliza como referencia sincera
        comprobar(EstrategiasVotacion.generarCandidatas(
                "dictadura", proyectos, proyectos, preferencia, semilla, 1000)
                .equals(List.of(preferencia)), "Referencia de dictadura");

        // Con diez proyectos se limita la busqueda ordinal a 1000 candidatas
        List<String> grandes = new ArrayList<>();

        for (int i = 1; i <= 10; i++) {
            grandes.add("proyecto" + i);
        }

        List<List<String>> muestra = EstrategiasVotacion.generarCandidatas(
                "irv", grandes, grandes, grandes, semilla, 1000);

        comprobar(muestra.size() == 1000
                && new HashSet<>(muestra).size() == 1000
                && muestra.get(0).equals(grandes)
                && muestra.stream().allMatch(p -> p.size() == 10
                    && new HashSet<>(p).equals(new HashSet<>(grandes))),
                "Limite de candidatas IRV");

        comprobar(muestra.equals(EstrategiasVotacion.generarCandidatas(
                "irv", grandes, grandes, grandes, semilla, 1000)),
                "Reproducibilidad de candidatas");

        // Informacion parcial: completar solo con papeletas observadas
        List<List<String>> observadas = List.of(
                List.of("biblioteca"), List.of("bicicletas"));

        List<List<String>> estimado = EstrategiasVotacion.estimarPerfil(
                observadas, 4, semilla);

        comprobar(estimado.size() == 4
                && estimado.subList(0, 2).equals(observadas)
                && observadas.containsAll(estimado),
                "Estimacion con informacion parcial");

        comprobar(estimado.equals(EstrategiasVotacion.estimarPerfil(
                observadas, 4, semilla)), "Reproducibilidad de sondeos");

        // Informacion completa: no hace falta imputar ninguna papeleta
        List<List<String>> otros = List.of(
                List.of("biblioteca"), List.of("biblioteca"),
                List.of("bicicletas"), List.of("bicicletas"));

        comprobar(EstrategiasVotacion.estimarPerfil(otros, 4, semilla)
                .equals(otros), "Perfil con informacion completa");

        // Ganadores hipoteticos al mantener o modificar el voto
        String sincero = EstrategiasVotacion.evaluarPapeleta(
                "pluralidad", otros, List.of("deporte"), proyectos, proyectos);

        String estrategico = EstrategiasVotacion.evaluarPapeleta(
                "pluralidad", otros, List.of("bicicletas"), proyectos, proyectos);

        comprobar(sincero.equals("biblioteca")
                && estrategico.equals("bicicletas"), "Cambio de ganador");

        // Mejora: preferir bicicletas frente a biblioteca
        comprobar(EstrategiasVotacion.valorObjetivo(
                "mejora", estrategico, preferencia)
                > EstrategiasVotacion.valorObjetivo(
                "mejora", sincero, preferencia), "Objetivo de mejora");

        // Defensa: evitar biblioteca cuando es la ultima opcion
        comprobar(EstrategiasVotacion.valorObjetivo(
                "defensiva", sincero, preferencia) == 0
                && EstrategiasVotacion.valorObjetivo(
                "defensiva", estrategico, preferencia) == 1,
                "Objetivo defensivo con tres proyectos");

        // Con cuatro proyectos biblioteca deja de ser la ultima opcion
        List<String> preferencia4 = List.of(
                "deporte", "bicicletas", "biblioteca", "descanso");

        comprobar(EstrategiasVotacion.valorObjetivo(
                "defensiva", sincero, preferencia4) == 1
                && EstrategiasVotacion.valorObjetivo(
                "defensiva", estrategico, preferencia4) == 1
                && EstrategiasVotacion.valorObjetivo(
                "defensiva", "descanso", preferencia4) == 0,
                "Objetivo defensivo con cuatro proyectos");

        System.out.println("Todas las pruebas de estrategias han pasado correctamente.");
    }

    // Metodo auxiliar para comprobar cada resultado
    private static void comprobar(boolean condicion, String nombre) {

        if (!condicion) {
            throw new AssertionError("[FAIL] " + nombre);
        }

        System.out.println("[PASS] " + nombre);
    }
}