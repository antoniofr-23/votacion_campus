package votacion;

import java.util.*;

public class ReglasVotacion {

    // Punto de entrada para todas las reglas (Roi anadira aqui el resto)
    public static String calcularGanador(
            String regla,
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            List<String> desempate) {

        if ("pluralidad".equalsIgnoreCase(regla)) {
            return calcularPluralidad(papeletas, proyectos, desempate);
        }
        throw new IllegalArgumentException("Regla no implementada: " + regla);
    }

    // Pluralidad: cuenta solo la primera opcion de cada papeleta y desempata con tau
    public static String calcularPluralidad(
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            List<String> desempate) {

        Map<String, Integer> conteo = new HashMap<>();
        for (String p : proyectos) {
            conteo.put(p, 0);
        }

        for (List<String> lista : papeletas.values()) {
            if (!lista.isEmpty()) {
                String primera = lista.get(0);
                if (conteo.containsKey(primera)) {
                    conteo.put(primera, conteo.get(primera) + 1);
                }
            }
        }

        // Recorremos en el orden de desempate tau y usamos '>' estricto
        String ganador = desempate.get(0);
        int maxVotos = -1;
        for (String p : desempate) {
            int votos = conteo.getOrDefault(p, 0);
            if (votos > maxVotos) {
                maxVotos = votos;
                ganador = p;
            }
        }
        return ganador;
    }
}