package votacion;

import java.util.*;
import java.math.BigInteger;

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

    // MES: cada votante recibe la misma parte del presupuesto
    public static List<String> calcularMES(
            Map<String, List<String>> papeletas,
            Map<String, Integer> costes,
            int presupuesto,
            List<String> desempate) {

        validarEntradas(papeletas, costes, presupuesto, desempate);

        Map<String, Fraccion> saldos = new HashMap<>();
        Map<String, List<String>> partidarios = new HashMap<>();

        for (String proyecto : desempate) {
            partidarios.put(proyecto, new ArrayList<>());
        }

        Fraccion saldoInicial =
                Fraccion.de(presupuesto).dividir(papeletas.size());

        for (String votante : papeletas.keySet()) {

            saldos.put(votante, saldoInicial);

            for (String proyecto : papeletas.get(votante)) {
                partidarios.get(proyecto).add(votante);
            }
        }

        List<String> pendientes = new ArrayList<>(desempate);
        List<String> financiados = new ArrayList<>();

        while (!pendientes.isEmpty()) {

            String elegido = null;
            Fraccion mejorCuota = null;

            // Elegimos el proyecto con la menor cuota factible
            for (String proyecto : pendientes) {

                List<Fraccion> disponibles = new ArrayList<>();

                for (String votante : partidarios.get(proyecto)) {
                    disponibles.add(saldos.get(votante));
                }

                Fraccion cuota =
                        calcularCuota(costes.get(proyecto), disponibles);

                if (cuota != null && (mejorCuota == null
                        || cuota.compareTo(mejorCuota) < 0)) {

                    elegido = proyecto;
                    mejorCuota = cuota;
                }
            }

            // No completamos con otra regla si sobran fondos
            if (elegido == null) {
                break;
            }

            for (String votante : partidarios.get(elegido)) {

                Fraccion saldo = saldos.get(votante);

                Fraccion pago = saldo.compareTo(mejorCuota) < 0
                        ? saldo : mejorCuota;

                saldos.put(votante, saldo.restar(pago));
            }

            financiados.add(elegido);
            pendientes.remove(elegido);
        }

        return financiados;
    }

    // Calcula la menor cuota que permite pagar el proyecto.
    // null indica que los partidarios no tienen suficiente saldo.
    private static Fraccion calcularCuota(
            int coste, List<Fraccion> saldos) {

        saldos.sort(Comparator.naturalOrder());

        Fraccion restante = Fraccion.de(coste);

        for (int i = 0; i < saldos.size(); i++) {

            Fraccion cuota =
                    restante.dividir(saldos.size() - i);

            Fraccion saldo = saldos.get(i);

            if (saldo.compareTo(cuota) >= 0) {
                return cuota;
            }

            // Este votante aporta todo su saldo y se reparte lo que falta
            restante = restante.restar(saldo);
        }

        return null;
    }

    // Fracciones exactas para evitar errores de redondeo en cuotas y empates
    private record Fraccion(
            BigInteger numerador,
            BigInteger denominador)
            implements Comparable<Fraccion> {

        private Fraccion {

            BigInteger mcd = numerador.gcd(denominador);

            numerador = numerador.divide(mcd);
            denominador = denominador.divide(mcd);
        }

        private static Fraccion de(int valor) {

            return new Fraccion(
                    BigInteger.valueOf(valor),
                    BigInteger.ONE);
        }

        private Fraccion restar(Fraccion otra) {

            return new Fraccion(
                    numerador.multiply(otra.denominador)
                            .subtract(otra.numerador.multiply(denominador)),
                    denominador.multiply(otra.denominador));
        }

        private Fraccion dividir(int divisor) {

            return new Fraccion(
                    numerador,
                    denominador.multiply(BigInteger.valueOf(divisor)));
        }

        @Override
        public int compareTo(Fraccion otra) {

            return numerador.multiply(otra.denominador)
                    .compareTo(otra.numerador.multiply(denominador));
        }
    }

    // Contraejemplo: proyectos reclamados y grupo infrarrepresentado
    public record ContraejemploEJR(
            List<String> proyectos,
            List<String> votantes) {}

    public static boolean cumpleEJR(
            Map<String, List<String>> papeletas,
            Map<String, Integer> costes,
            int presupuesto,
            List<String> financiados) {

        return buscarContraejemploEJR(
                papeletas, costes, presupuesto, financiados).isEmpty();
    }

    // Verificacion exacta segun el anexo A.5 de la memoria
    public static Optional<ContraejemploEJR> buscarContraejemploEJR(
            Map<String, List<String>> papeletas,
            Map<String, Integer> costes,
            int presupuesto,
            List<String> financiados) {

        List<String> proyectos = new ArrayList<>(costes.keySet());
        Collections.sort(proyectos);

        validarEntradas(papeletas, costes, presupuesto, proyectos);

        Set<String> seleccionados = new HashSet<>(financiados);

        if (seleccionados.size() != financiados.size()
                || !costes.keySet().containsAll(seleccionados)) {

            throw new IllegalArgumentException(
                    "Seleccion presupuestaria invalida");
        }

        long gasto = financiados.stream()
                .mapToLong(costes::get).sum();

        if (gasto > presupuesto) {

            throw new IllegalArgumentException(
                    "Seleccion no factible");
        }

        Map<String, Set<String>> aprobaciones = new TreeMap<>();
        Map<String, Integer> satisfaccion = new HashMap<>();

        for (String votante : papeletas.keySet()) {

            Set<String> aprobados =
                    new HashSet<>(papeletas.get(votante));

            aprobaciones.put(votante, aprobados);

            int cantidad = 0;

            for (String proyecto : financiados) {

                if (aprobados.contains(proyecto)) {
                    cantidad++;
                }
            }

            satisfaccion.put(votante, cantidad);
        }

        return recorrerSubconjuntosEJR(
                proyectos, 0, new ArrayList<>(), 0L,
                aprobaciones, satisfaccion, costes, presupuesto);
    }

    private static Optional<ContraejemploEJR> recorrerSubconjuntosEJR(
            List<String> proyectos,
            int inicio,
            List<String> subconjunto,
            long costeActual,
            Map<String, Set<String>> aprobaciones,
            Map<String, Integer> satisfaccion,
            Map<String, Integer> costes,
            int presupuesto) {

        int n = aprobaciones.size();

        for (int i = inicio; i < proyectos.size(); i++) {

            String proyecto = proyectos.get(i);

            long coste = costeActual + costes.get(proyecto);

            // Ni siquiera el conjunto de todos los votantes puede pagarlo
            if (coste > presupuesto) {
                continue;
            }

            subconjunto.add(proyecto);

            // X_Y: votantes que aprueban Y y reciben menos de |Y|
            List<String> grupo = new ArrayList<>();

            for (String votante : aprobaciones.keySet()) {

                if (satisfaccion.get(votante) < subconjunto.size()
                        && aprobaciones.get(votante)
                                .containsAll(subconjunto)) {

                    grupo.add(votante);
                }
            }

            // cost(Y) <= |X_Y| * B / n, sin division ni redondeo
            if (!grupo.isEmpty()
                    && coste * n <= (long) grupo.size() * presupuesto) {

                return Optional.of(new ContraejemploEJR(
                        List.copyOf(subconjunto),
                        List.copyOf(grupo)));
            }

            Optional<ContraejemploEJR> encontrado =
                    recorrerSubconjuntosEJR(
                            proyectos, i + 1, subconjunto, coste,
                            aprobaciones, satisfaccion, costes,
                            presupuesto);

            if (encontrado.isPresent()) {
                return encontrado;
            }

            subconjunto.remove(subconjunto.size() - 1);
        }

        return Optional.empty();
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