package votacion;

import java.util.*;

public class AxiomasElectorales {

    // Una prueba no aplicable no cuenta como un axioma satisfecho
    public enum Resultado {
        CUMPLE, INCUMPLE, NO_APLICA
    }

    // Ganador que vence estrictamente a cada rival por mayoria
    public static Optional<String> ganadorCondorcet(
            Map<String, List<String>> perfilOrdinal,
            List<String> proyectos) {

        validarPerfil(perfilOrdinal, proyectos, false);

        for (String candidato : proyectos) {

            boolean venceATodos = true;

            for (String rival : proyectos) {

                if (candidato.equals(rival)) {
                    continue;
                }

                int apoyos = 0;

                for (List<String> orden : perfilOrdinal.values()) {

                    if (orden.indexOf(candidato) < orden.indexOf(rival)) {
                        apoyos++;
                    }
                }

                if (apoyos <= perfilOrdinal.size() / 2) {
                    venceATodos = false;
                    break;
                }
            }

            if (venceATodos) {
                return Optional.of(candidato);
            }
        }

        return Optional.empty();
    }

    // En aprobacion se compara con el perfil ordinal asociado
    public static Resultado evaluarCondorcet(
            String regla,
            Map<String, List<String>> perfilOrdinal,
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            List<String> desempate) {

        boolean aprobacion = "aprobacion".equalsIgnoreCase(regla);

        validarPerfil(papeletas, proyectos, aprobacion);

        if (!perfilOrdinal.keySet().equals(papeletas.keySet())
                || (!aprobacion && !perfilOrdinal.equals(papeletas))) {

            throw new IllegalArgumentException(
                    "Perfiles sinceros incompatibles");
        }

        Optional<String> condorcet =
                ganadorCondorcet(perfilOrdinal, proyectos);

        if (condorcet.isEmpty()) {
            return Resultado.NO_APLICA;
        }

        String ganador = calcularGanador(
                regla, papeletas, proyectos, desempate);

        return ganador.equals(condorcet.get())
                ? Resultado.CUMPLE : Resultado.INCUMPLE;
    }

    // Comprueba una elevacion individual del ganador
    public static Resultado evaluarMonotonia(
            String regla,
            Map<String, List<String>> original,
            Map<String, List<String>> transformado,
            List<String> proyectos,
            List<String> desempate) {

        boolean aprobacion = "aprobacion".equalsIgnoreCase(regla);

        validarPerfil(original, proyectos, aprobacion);
        validarPerfil(transformado, proyectos, aprobacion);

        if (!original.keySet().equals(transformado.keySet())) {
            throw new IllegalArgumentException("Los censos deben coincidir");
        }

        String ganador = calcularGanador(
                regla, original, proyectos, desempate);

        int modificados = 0;

        for (String votante : original.keySet()) {

            List<String> antes = original.get(votante);
            List<String> despues = transformado.get(votante);

            if (aprobacion) {

                Set<String> anteriores = new HashSet<>(antes);
                Set<String> posteriores = new HashSet<>(despues);

                if (anteriores.equals(posteriores)) {
                    continue;
                }

                if (!anteriores.add(ganador)
                        || !anteriores.equals(posteriores)) {

                    return Resultado.NO_APLICA;
                }

            } else {

                if (antes.equals(despues)) {
                    continue;
                }

                if (despues.indexOf(ganador) >= antes.indexOf(ganador)) {
                    return Resultado.NO_APLICA;
                }

                List<String> restoAntes = new ArrayList<>(antes);
                List<String> restoDespues = new ArrayList<>(despues);

                restoAntes.remove(ganador);
                restoDespues.remove(ganador);

                if (!restoAntes.equals(restoDespues)) {
                    return Resultado.NO_APLICA;
                }
            }

            modificados++;
        }

        if (modificados != 1) {
            return Resultado.NO_APLICA;
        }

        String nuevoGanador = calcularGanador(
                regla, transformado, proyectos, desempate);

        return ganador.equals(nuevoGanador)
                ? Resultado.CUMPLE : Resultado.INCUMPLE;
    }

    // Orden social estricto de las reglas ordinales
    public static List<String> calcularOrdenSocial(
            String regla,
            Map<String, List<String>> perfil,
            List<String> proyectos,
            List<String> desempate) {

        validarPerfil(perfil, proyectos, false);

        if (desempate.size() != proyectos.size()
                || !new HashSet<>(desempate)
                        .equals(new HashSet<>(proyectos))) {

            throw new IllegalArgumentException("Desempate invalido");
        }

        String nombre = regla.toLowerCase(Locale.ROOT);

        if ("kemeny".equals(nombre)) {

            return ReglasVotacion.calcularOrdenKemeny(
                    perfil, proyectos, desempate);
        }

        if ("dictadura".equals(nombre)) {

            if (!perfil.containsKey("votante1")) {
                throw new IllegalArgumentException("Falta el dictador");
            }

            return List.copyOf(perfil.get("votante1"));
        }

        if ("irv".equals(nombre) || "stv".equals(nombre)) {

            return calcularOrdenIRV(perfil, proyectos, desempate);
        }

        Map<String, Integer> puntos = new HashMap<>();

        for (String proyecto : proyectos) {
            puntos.put(proyecto, 0);
        }

        switch (nombre) {

            case "pluralidad" -> {

                for (List<String> papeleta : perfil.values()) {
                    puntos.merge(papeleta.get(0), 1, Integer::sum);
                }
            }

            case "borda" -> {

                for (List<String> papeleta : perfil.values()) {

                    for (int i = 0; i < papeleta.size(); i++) {

                        puntos.merge(papeleta.get(i),
                                proyectos.size() - 1 - i, Integer::sum);
                    }
                }
            }

            case "copeland" -> {

                for (int i = 0; i < proyectos.size(); i++) {

                    for (int j = i + 1; j < proyectos.size(); j++) {

                        String a = proyectos.get(i);
                        String b = proyectos.get(j);

                        int votosA = 0;

                        for (List<String> papeleta : perfil.values()) {

                            if (papeleta.indexOf(a) < papeleta.indexOf(b)) {
                                votosA++;
                            }
                        }

                        int votosB = perfil.size() - votosA;

                        if (votosA > votosB) {

                            puntos.merge(a, 2, Integer::sum);

                        } else if (votosB > votosA) {

                            puntos.merge(b, 2, Integer::sum);

                        } else {

                            puntos.merge(a, 1, Integer::sum);
                            puntos.merge(b, 1, Integer::sum);
                        }
                    }
                }
            }

            default -> throw new IllegalArgumentException(
                    "Sin orden social ordinal para " + regla);
        }

        // La ordenacion estable mantiene tau en los empates
        List<String> orden = new ArrayList<>(desempate);

        orden.sort(Comparator.comparingInt(
                (String p) -> puntos.get(p)).reversed());

        return orden;
    }

    // IRV continua hasta que solo queda un proyecto
    private static List<String> calcularOrdenIRV(
            Map<String, List<String>> perfil,
            List<String> proyectos,
            List<String> desempate) {

        Set<String> activos = new LinkedHashSet<>(proyectos);
        List<String> eliminados = new ArrayList<>();

        while (activos.size() > 1) {

            Map<String, Integer> conteo = new HashMap<>();

            for (String proyecto : activos) {
                conteo.put(proyecto, 0);
            }

            for (List<String> papeleta : perfil.values()) {

                for (String proyecto : papeleta) {

                    if (activos.contains(proyecto)) {
                        conteo.merge(proyecto, 1, Integer::sum);
                        break;
                    }
                }
            }

            String eliminado = null;
            int minimo = Integer.MAX_VALUE;

            for (String proyecto : desempate) {

                if (activos.contains(proyecto)
                        && conteo.get(proyecto) <= minimo) {

                    minimo = conteo.get(proyecto);
                    eliminado = proyecto;
                }
            }

            activos.remove(eliminado);
            eliminados.add(eliminado);
        }

        eliminados.add(activos.iterator().next());
        Collections.reverse(eliminados);

        return eliminados;
    }

    // IIA ordinal: se conserva la comparacion social entre a y b
    public static Resultado evaluarIIA(
            String regla,
            Map<String, List<String>> original,
            Map<String, List<String>> transformado,
            List<String> proyectos,
            List<String> desempate,
            String a, String b) {

        if ("aprobacion".equalsIgnoreCase(regla)) {
            return Resultado.NO_APLICA;
        }

        validarPerfil(original, proyectos, false);
        validarPerfil(transformado, proyectos, false);

        if (!original.keySet().equals(transformado.keySet())
                || a.equals(b) || !proyectos.contains(a)
                || !proyectos.contains(b)) {

            throw new IllegalArgumentException(
                    "Comparacion IIA invalida");
        }

        // Excluimos pares identicos, sin una transformacion real
        if (original.equals(transformado)) {
            return Resultado.NO_APLICA;
        }

        for (String votante : original.keySet()) {

            List<String> antes = original.get(votante);
            List<String> despues = transformado.get(votante);

            if ((antes.indexOf(a) < antes.indexOf(b))
                    != (despues.indexOf(a) < despues.indexOf(b))) {

                return Resultado.NO_APLICA;
            }
        }

        List<String> ordenOriginal =
                calcularOrdenSocial(
                        regla, original, proyectos, desempate);

        List<String> ordenTransformado =
                calcularOrdenSocial(
                        regla, transformado, proyectos, desempate);

        return (ordenOriginal.indexOf(a) < ordenOriginal.indexOf(b))
                == (ordenTransformado.indexOf(a)
                        < ordenTransformado.indexOf(b))
                ? Resultado.CUMPLE : Resultado.INCUMPLE;
    }

    // Retirada de alternativas que no ganaron
    public static Resultado evaluarRetirada(
            String regla,
            Map<String, List<String>> perfil,
            List<String> proyectos,
            List<String> desempate,
            List<String> retirados) {

        boolean aprobacion = "aprobacion".equalsIgnoreCase(regla);

        validarPerfil(perfil, proyectos, aprobacion);

        Set<String> eliminados = new HashSet<>(retirados);

        if (eliminados.size() != retirados.size()
                || !proyectos.containsAll(eliminados)) {

            throw new IllegalArgumentException("Retirada invalida");
        }

        String ganador = calcularGanador(
                regla, perfil, proyectos, desempate);

        if (eliminados.isEmpty() || eliminados.contains(ganador)) {
            return Resultado.NO_APLICA;
        }

        List<String> restantes = proyectos.stream()
                .filter(p -> !eliminados.contains(p)).toList();

        List<String> nuevoTau = desempate.stream()
                .filter(p -> !eliminados.contains(p)).toList();

        Map<String, List<String>> restringido = new LinkedHashMap<>();

        for (String votante : perfil.keySet()) {

            restringido.put(votante, perfil.get(votante).stream()
                    .filter(p -> !eliminados.contains(p)).toList());
        }

        String nuevoGanador =
                calcularGanador(regla, restringido, restantes, nuevoTau);

        return ganador.equals(nuevoGanador)
                ? Resultado.CUMPLE : Resultado.INCUMPLE;
    }

        // Consistencia de dos electorados disjuntos
    public static Resultado evaluarConsistencia(
            String regla,
            Map<String, List<String>> primero,
            Map<String, List<String>> segundo,
            List<String> proyectos,
            List<String> desempate) {

        if ("dictadura".equalsIgnoreCase(regla)) {
            return Resultado.NO_APLICA;
        }

        boolean aprobacion = "aprobacion".equalsIgnoreCase(regla);

        validarPerfil(primero, proyectos, aprobacion);
        validarPerfil(segundo, proyectos, aprobacion);

        if (!Collections.disjoint(primero.keySet(), segundo.keySet())) {

            throw new IllegalArgumentException(
                    "Los electorados deben ser disjuntos");
        }

        String ganador1 = calcularGanador(
                regla, primero, proyectos, desempate);

        String ganador2 = calcularGanador(
                regla, segundo, proyectos, desempate);

        if (!ganador1.equals(ganador2)) {
            return Resultado.NO_APLICA;
        }

        Map<String, List<String>> union = new LinkedHashMap<>(primero);

        union.putAll(segundo);

        String ganadorUnion = calcularGanador(
                regla, union, proyectos, desempate);

        return ganador1.equals(ganadorUnion)
                ? Resultado.CUMPLE : Resultado.INCUMPLE;
    }

    // Reutilizamos las reglas electorales ya implementadas
    private static String calcularGanador(
            String regla,
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            List<String> desempate) {

        if (desempate.size() != proyectos.size()
                || !new HashSet<>(desempate)
                        .equals(new HashSet<>(proyectos))) {

            throw new IllegalArgumentException("Desempate invalido");
        }

        return ReglasVotacion.calcularGanador(
                regla, papeletas, proyectos, desempate);
    }

    // Validacion de perfiles ordinales y de aprobacion
    private static void validarPerfil(
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            boolean aprobacion) {

        Set<String> alternativas = new HashSet<>(proyectos);

        if (proyectos.isEmpty()
                || alternativas.size() != proyectos.size()
                || papeletas.isEmpty()) {

            throw new IllegalArgumentException("Perfil invalido");
        }

        for (List<String> papeleta : papeletas.values()) {

            Set<String> unicos = new HashSet<>(papeleta);

            if (unicos.size() != papeleta.size()
                    || !alternativas.containsAll(unicos)
                    || (!aprobacion && unicos.size() != proyectos.size())) {

                throw new IllegalArgumentException("Papeleta invalida");
            }
        }
    }
}