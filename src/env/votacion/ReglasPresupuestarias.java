package votacion;

import java.util.*;

public class ReglasPresupuestarias {

    // Regla voraz: financia los proyectos por orden de apoyos y desempate tau
    public static List<String> calcularVoraz(
            Map<String, List<String>> papeletas,
            Map<String, Integer> costes,
            int presupuesto,
            List<String> desempate) {

        validarEntradas(papeletas, costes, presupuesto, desempate);

        Map<String, Integer> apoyos = new HashMap<>();

        for (String proyecto : desempate) {
            apoyos.put(proyecto, 0);
        }

        // Cada aprobación aporta un punto al proyecto
        for (List<String> papeleta : papeletas.values()) {

            for (String proyecto : papeleta) {

                apoyos.merge(proyecto, 1, Integer::sum);
            }
        }

        // Partimos de tau: la ordenación estable conserva su prioridad en empates
        List<String> orden = new ArrayList<>(desempate);

        orden.sort(Comparator.comparingInt(
                (String p) -> apoyos.get(p)).reversed());

        List<String> financiados = new ArrayList<>();

        int restante = presupuesto;

        // Si un proyecto no cabe, continuamos con los siguientes
        for (String proyecto : orden) {

            int coste = costes.get(proyecto);

            if (coste <= restante) {

                financiados.add(proyecto);
                restante -= coste;
            }
        }

        return financiados;
    }

    // Validación común para las reglas presupuestarias
    private static void validarEntradas(
            Map<String, List<String>> papeletas,
            Map<String, Integer> costes,
            int presupuesto,
            List<String> desempate) {

        if (presupuesto <= 0 || papeletas.isEmpty() || costes.isEmpty()) {

            throw new IllegalArgumentException(
                    "Escenario presupuestario inválido");
        }

        for (int coste : costes.values()) {

            if (coste <= 0) {

                throw new IllegalArgumentException(
                        "Los costes deben ser positivos");
            }
        }

        if (desempate.size() != costes.size()
                || !new HashSet<>(desempate).equals(costes.keySet())) {

            throw new IllegalArgumentException("Desempate inválido");
        }

        for (List<String> papeleta : papeletas.values()) {

            Set<String> unicos = new HashSet<>(papeleta);

            if (unicos.size() != papeleta.size()
                    || !costes.keySet().containsAll(unicos)) {

                throw new IllegalArgumentException(
                        "Papeleta de aprobación inválida");
            }
        }
    }
}