package votacion;

import java.util.*;

public class MetricasElectorales {

    // Metricas para elecciones de un unico proyecto
    public record Prioridad(
            double bordaNormalizada,
            double bienestar,
            double bienestarMaximo,
            double distorsion,
            AxiomasElectorales.Resultado condorcet) {}

    // Metricas para elecciones presupuestarias
    public record Presupuesto(
            int gasto,
            int sobrante,
            double fraccionGastada,
            double satisfaccionMedia,
            double porcentajeSinCobertura,
            boolean exhaustiva,
            Map<String, Integer> satisfaccionIndividual) {}

    // Metricas individuales de comportamiento estrategico
    public record Estrategia(
            boolean cambioPapeleta,
            boolean cambioGanador,
            int mejoraOrdinal,
            double variacionUtilidad,
            boolean amenazaReal,
            boolean bloqueo,
            boolean cambioInnecesario,
            boolean cambioPerjudicial) {}

    // Genera utilidades mediante incrementos exponenciales
    public static Map<String, Double> generarUtilidades(
            List<String> preferencia, Random aleatorio) {

        int m = preferencia.size();

        if (m == 0 || new HashSet<>(preferencia).size() != m) {
            throw new IllegalArgumentException("Preferencia invalida");
        }

        Map<String, Double> utilidades = new LinkedHashMap<>();

        if (m == 1) {
            utilidades.put(preferencia.get(0), 1.0);
            return utilidades;
        }

        double[] incrementos = new double[m - 1];
        double suma = 0;

        for (int i = 0; i < incrementos.length; i++) {

            double u;

            do {
                u = aleatorio.nextDouble();
            } while (u == 0);

            incrementos[i] = -Math.log1p(-u);
            suma += incrementos[i];
        }

        double restante = suma;

        for (int i = 0; i < m; i++) {

            double utilidad = i == m - 1 ? 0 : restante / suma;

            utilidades.put(preferencia.get(i), utilidad);

            if (i < incrementos.length) {
                restante -= incrementos[i];
            }
        }

        return utilidades;
    }

    // Calcula las metricas utilizando las preferencias verdaderas
    public static Prioridad calcularPrioridad(
            String ganador,
            Map<String, List<String>> preferencias,
            Map<String, Map<String, Double>> utilidades,
            List<String> proyectos) {

        if (!proyectos.contains(ganador)
                || !preferencias.keySet().equals(utilidades.keySet())) {
            throw new IllegalArgumentException("Datos de evaluacion invalidos");
        }

        Optional<String> condorcet =
                AxiomasElectorales.ganadorCondorcet(preferencias, proyectos);

        int n = preferencias.size();
        int m = proyectos.size();

        Map<String, Double> bienestarProyectos = new LinkedHashMap<>();

        for (String proyecto : proyectos) {
            bienestarProyectos.put(proyecto, 0.0);
        }

        double puntosBorda = 0;

        List<String> votantes = new ArrayList<>(preferencias.keySet());
        Collections.sort(votantes);

        for (String votante : votantes) {

            List<String> orden = preferencias.get(votante);

            puntosBorda += m - 1 - orden.indexOf(ganador);

            Map<String, Double> valores = utilidades.get(votante);

            if (!valores.keySet().equals(new HashSet<>(proyectos))) {
                throw new IllegalArgumentException("Utilidades incompletas");
            }

            for (String proyecto : proyectos) {

                double utilidad = valores.get(proyecto);

                if (!Double.isFinite(utilidad)
                        || utilidad < 0 || utilidad > 1) {
                    throw new IllegalArgumentException("Utilidad invalida");
                }

                bienestarProyectos.merge(proyecto, utilidad, Double::sum);
            }
        }

        double bordaNormalizada = m == 1
                ? 1.0 : puntosBorda / ((double) n * (m - 1));

        double bienestar = bienestarProyectos.get(ganador);

        double bienestarMaximo = Collections.max(bienestarProyectos.values());

        double distorsion = bienestar == 0
                ? Double.POSITIVE_INFINITY
                : bienestarMaximo / bienestar;

        AxiomasElectorales.Resultado resultadoCondorcet;

        if (condorcet.isEmpty()) {
            resultadoCondorcet = AxiomasElectorales.Resultado.NO_APLICA;
        } else if (ganador.equals(condorcet.get())) {
            resultadoCondorcet = AxiomasElectorales.Resultado.CUMPLE;
        } else {
            resultadoCondorcet = AxiomasElectorales.Resultado.INCUMPLE;
        }

        return new Prioridad(
                bordaNormalizada, bienestar,
                bienestarMaximo, distorsion, resultadoCondorcet);
    }

    // Calcula la satisfaccion y el aprovechamiento del presupuesto
    public static Presupuesto calcularPresupuesto(
            Map<String, List<String>> aprobaciones,
            Map<String, Integer> costes,
            int presupuesto,
            List<String> financiados) {

        Set<String> seleccion = new HashSet<>(financiados);

        if (presupuesto <= 0 || aprobaciones.isEmpty() || costes.isEmpty()
                || seleccion.size() != financiados.size()
                || !costes.keySet().containsAll(seleccion)) {
            throw new IllegalArgumentException("Escenario presupuestario invalido");
        }

        for (int coste : costes.values()) {
            if (coste <= 0) {
                throw new IllegalArgumentException("Coste invalido");
            }
        }

        long gastoTotal = 0;

        for (String proyecto : financiados) {
            gastoTotal += costes.get(proyecto);
        }

        if (gastoTotal > presupuesto) {
            throw new IllegalArgumentException("Seleccion no factible");
        }

        int gasto = (int) gastoTotal;
        int sobrante = presupuesto - gasto;

        int sinCobertura = 0;
        long satisfaccionTotal = 0;

        Map<String, Integer> satisfaccionIndividual = new LinkedHashMap<>();

        for (String votante : aprobaciones.keySet()) {

            List<String> papeleta = aprobaciones.get(votante);

            if (new HashSet<>(papeleta).size() != papeleta.size()
                    || !costes.keySet().containsAll(papeleta)) {
                throw new IllegalArgumentException("Aprobaciones invalidas");
            }

            int satisfaccion = 0;

            for (String proyecto : papeleta) {

                if (seleccion.contains(proyecto)) {
                    satisfaccion++;
                }
            }

            satisfaccionIndividual.put(votante, satisfaccion);
            satisfaccionTotal += satisfaccion;

            if (satisfaccion == 0) {
                sinCobertura++;
            }
        }

        boolean exhaustiva = true;

        for (String proyecto : costes.keySet()) {

            if (!seleccion.contains(proyecto)
                    && costes.get(proyecto) <= sobrante) {
                exhaustiva = false;
                break;
            }
        }

        return new Presupuesto(
                gasto,
                sobrante,
                (double) gasto / presupuesto,
                (double) satisfaccionTotal / aprobaciones.size(),
                100.0 * sinCobertura / aprobaciones.size(),
                exhaustiva,
                Map.copyOf(satisfaccionIndividual));
    }

    // Compara el resultado sincero con el resultado real
    public static Estrategia calcularEstrategia(
            List<String> preferencia,
            Map<String, Double> utilidades,
            List<String> papeletaSincera,
            List<String> papeletaEmitida,
            String ganadorSincero,
            String ganadorReal,
            boolean aprobacion) {

        int posicionSincera = preferencia.indexOf(ganadorSincero);
        int posicionReal = preferencia.indexOf(ganadorReal);

        if (posicionSincera < 0 || posicionReal < 0
                || !utilidades.containsKey(ganadorSincero)
                || !utilidades.containsKey(ganadorReal)) {
            throw new IllegalArgumentException("Ganadores invalidos");
        }

        boolean cambioPapeleta = aprobacion
                ? !new HashSet<>(papeletaSincera)
                        .equals(new HashSet<>(papeletaEmitida))
                : !papeletaSincera.equals(papeletaEmitida);

        boolean cambioGanador = !ganadorSincero.equals(ganadorReal);

        int mejoraOrdinal = posicionSincera - posicionReal;

        double variacionUtilidad =
                utilidades.get(ganadorReal) - utilidades.get(ganadorSincero);

        String peorProyecto = preferencia.getLast();

        boolean amenazaReal = ganadorSincero.equals(peorProyecto);

        boolean bloqueo = amenazaReal && !ganadorReal.equals(peorProyecto);

        boolean cambioInnecesario = cambioPapeleta && !cambioGanador;

        boolean cambioPerjudicial = cambioPapeleta && mejoraOrdinal < 0;

        return new Estrategia(
                cambioPapeleta, cambioGanador,
                mejoraOrdinal, variacionUtilidad,
                amenazaReal, bloqueo,
                cambioInnecesario, cambioPerjudicial);
    }
}