package votacion;

import java.util.*;

public class EstrategiasVotacion {

    // Completa el perfil observado mediante muestreo con reemplazo
    public static List<List<String>> estimarPerfil(
            List<List<String>> observadas,
            int totalOtros,
            long semilla) {

        if (observadas.size() > totalOtros
                || (observadas.isEmpty() && totalOtros > 0)) {

            throw new IllegalArgumentException("Informacion insuficiente");
        }

        List<List<String>> estimacion = new ArrayList<>();

        for (List<String> papeleta : observadas) {
            estimacion.add(new ArrayList<>(papeleta));
        }

        Random aleatorio = new Random(semilla);

        // Solo sorteamos a partir de las papeletas realmente observadas
        while (estimacion.size() < totalOtros) {

            int indice = aleatorio.nextInt(observadas.size());

            estimacion.add(new ArrayList<>(observadas.get(indice)));
        }

        return estimacion;
    }

    // Genera las papeletas candidatas segun la regla electoral
    public static List<List<String>> generarCandidatas(
            String regla,
            List<String> proyectos,
            List<String> desempate,
            List<String> sincera,
            long semilla,
            int maxCandidatas) {

        List<String> orden = new ArrayList<>();

        for (String proyecto : desempate) {
            if (proyectos.contains(proyecto)) {
                orden.add(proyecto);
            }
        }

        int m = orden.size();

        if (m == 0 || m > 10 || maxCandidatas < 1) {
            throw new IllegalArgumentException("Configuracion invalida");
        }

        Set<List<String>> candidatas = new LinkedHashSet<>();

        List<String> papeletaSincera = new ArrayList<>(sincera);

        if ("aprobacion".equalsIgnoreCase(regla)) {
            papeletaSincera.sort(
                    Comparator.comparingInt(orden::indexOf));
        }

        // Incluimos siempre la papeleta sincera
        candidatas.add(papeletaSincera);

        switch (regla.toLowerCase(Locale.ROOT)) {

            case "pluralidad" -> {

                // Probamos cada proyecto como primera opcion
                for (String proyecto : orden) {
                    candidatas.add(List.of(proyecto));
                }
            }

            case "aprobacion" -> {

                // Enumeramos todos los subconjuntos posibles
                int total = 1 << m;

                for (int mascara = 0; mascara < total; mascara++) {

                    List<String> aprobados = new ArrayList<>();

                    for (int i = 0; i < m; i++) {

                        if ((mascara & (1 << i)) != 0) {
                            aprobados.add(orden.get(i));
                        }
                    }

                    candidatas.add(aprobados);
                }
            }

            case "dictadura" -> {
                // La dictadura se mantiene como referencia sincera
            }

            case "borda", "copeland", "kemeny", "irv", "stv" -> {

                long factorial = 1;

                for (int i = 2; i <= m; i++) {
                    factorial *= i;
                }

                if (m <= 5 || factorial <= maxCandidatas) {

                    generarPermutaciones(
                            new ArrayList<>(),
                            orden,
                            candidatas);

                } else {

                    // Muestreo reproducible de ordenes sin reemplazo
                    Random aleatorio = new Random(semilla);

                    int objetivo = (int) Math.min(
                            factorial, maxCandidatas);

                    while (candidatas.size() < objetivo) {

                        List<String> candidata = new ArrayList<>(orden);

                        Collections.shuffle(candidata, aleatorio);

                        candidatas.add(candidata);
                    }
                }
            }

            default -> throw new IllegalArgumentException(
                    "Regla desconocida: " + regla);
        }

        List<List<String>> resultado = new ArrayList<>(candidatas);

        // La papeleta sincera siempre tiene prioridad en caso de empate
        resultado.remove(papeletaSincera);

        // Ordenamos las restantes lexicograficamente segun tau
        resultado.sort((a, b) -> compararPapeletas(a, b, orden));

        resultado.add(0, papeletaSincera);

        return resultado;
    }

    // Generacion exhaustiva de ordenes mediante recursion
    private static void generarPermutaciones(
            List<String> prefijo,
            List<String> restantes,
            Set<List<String>> resultado) {

        if (restantes.isEmpty()) {
            resultado.add(new ArrayList<>(prefijo));
            return;
        }

        for (String proyecto : restantes) {

            List<String> nuevoPrefijo = new ArrayList<>(prefijo);
            nuevoPrefijo.add(proyecto);

            List<String> nuevosRestantes = new ArrayList<>(restantes);
            nuevosRestantes.remove(proyecto);

            generarPermutaciones(
                    nuevoPrefijo,
                    nuevosRestantes,
                    resultado);
        }
    }

    // Comparacion lexicografica de papeletas utilizando tau
    private static int compararPapeletas(
            List<String> a,
            List<String> b,
            List<String> desempate) {

        int longitud = Math.min(a.size(), b.size());

        for (int i = 0; i < longitud; i++) {

            int posicionA = desempate.indexOf(a.get(i));
            int posicionB = desempate.indexOf(b.get(i));

            if (posicionA != posicionB) {
                return Integer.compare(posicionA, posicionB);
            }
        }

        return Integer.compare(a.size(), b.size());
    }

    // Calcula el ganador hipotetico de una papeleta candidata
    public static String evaluarPapeleta(
            String regla,
            List<List<String>> perfilEstimado,
            List<String> candidata,
            List<String> proyectos,
            List<String> desempate) {

        Map<String, List<String>> perfil = new LinkedHashMap<>();

        for (int i = 0; i < perfilEstimado.size(); i++) {

            perfil.put("otro" + i, perfilEstimado.get(i));
        }

        perfil.put("propio", candidata);

        return ReglasVotacion.calcularGanador(
                regla, perfil, proyectos, desempate);
    }

    // Devuelve el valor de un ganador segun el objetivo del votante
    public static int valorObjetivo(
            String objetivo,
            String ganador,
            List<String> preferenciaVerdadera) {

        int posicion = preferenciaVerdadera.indexOf(ganador);

        if (posicion < 0) {
            throw new IllegalArgumentException("Ganador desconocido");
        }

        return switch (objetivo) {

            // Cuanto mas preferido sea el ganador, mayor valor
            case "mejora" -> preferenciaVerdadera.size() - posicion;

            // Evitar la ultima opcion, sin distinguir entre las demas
            case "defensiva" ->
                    posicion == preferenciaVerdadera.size() - 1 ? 0 : 1;

            default -> throw new IllegalArgumentException(
                    "Objetivo desconocido: " + objetivo);
        };
    }
}