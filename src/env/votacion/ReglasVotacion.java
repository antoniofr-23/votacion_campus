package votacion;

import java.util.*;

public class ReglasVotacion {

    // Punto de entrada para todas las reglas de votación
    public static String calcularGanador(
            String regla,
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            List<String> desempate) {

        return switch (regla.toLowerCase(Locale.ROOT)) {
            case "pluralidad" ->
                    calcularPluralidad(papeletas, proyectos, desempate);

            case "borda" ->
                    calcularBorda(papeletas, proyectos, desempate);

            case "copeland" ->
                    calcularCopeland(papeletas, proyectos, desempate);

            case "irv", "stv" ->
                    calcularIRV(papeletas, proyectos, desempate);

            case "aprobacion" ->
                    calcularAprobacion(papeletas, proyectos, desempate);

            case "dictadura" ->
                    calcularDictadura(papeletas, proyectos);

            case "kemeny" ->
                    calcularKemeny(papeletas, proyectos, desempate);

            default ->
                    throw new IllegalArgumentException(
                            "Regla no implementada: " + regla);
        };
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

        return elegirMayorPuntuacion(conteo, desempate);
    }

    // Borda: asigna puntos segun la posicion de cada proyecto en las papeletas
    public static String calcularBorda(
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            List<String> desempate) {

        Map<String, Integer> puntuaciones = new HashMap<>();

        for (String proyecto : proyectos) {
            puntuaciones.put(proyecto, 0);
        }
        // Numero de proyectos para calcular los puntos de cada posicion
        int m = proyectos.size();

        // Recorremos las papeletas y acumulamos los puntos de cada proyecto
        for (List<String> papeleta : papeletas.values()) {

            for (int posicion = 0; posicion < papeleta.size(); posicion++) {

                String proyecto = papeleta.get(posicion);
                int puntos = m - 1 - posicion;

                puntuaciones.merge(proyecto, puntos, Integer::sum);
            }
        }

        return elegirMayorPuntuacion(puntuaciones, desempate);
    }

    // Copeland: compara los proyectos por parejas y suma los puntos obtenidos
    public static String calcularCopeland(
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            List<String> desempate) {

        Map<String, Integer> puntuaciones = new HashMap<>();

        for (String proyecto : proyectos) {
            puntuaciones.put(proyecto, 0);
        }

        // Recorremos todas las parejas de proyectos sin repetir comparaciones
        for (int i = 0; i < proyectos.size(); i++) {

            for (int j = i + 1; j < proyectos.size(); j++) {

                String a = proyectos.get(i);
                String b = proyectos.get(j);

                int votosA = 0;
                int votosB = 0;
                // Contamos cuantos votantes prefieren cada proyecto frente al otro
                for (List<String> papeleta : papeletas.values()) {

                    if (papeleta.indexOf(a) < papeleta.indexOf(b)) {
                        votosA++;
                    } else {
                        votosB++;
                    }
                }
                // Victoria = 2 puntos, empate = 1 punto y derrota = 0 puntos
                // Multiplicamos por dos la puntuacion original para trabajar con enteros
                if (votosA > votosB) {
                    puntuaciones.merge(a, 2, Integer::sum);
                } else if (votosB > votosA) {
                    puntuaciones.merge(b, 2, Integer::sum);
                } else {
                    puntuaciones.merge(a, 1, Integer::sum);
                    puntuaciones.merge(b, 1, Integer::sum);
                }
            }
        }

        return elegirMayorPuntuacion(puntuaciones, desempate);
    }

    // IRV: elimina sucesivamente el proyecto menos votado y transfiere sus votos a la siguiente opcion activa
    public static String calcularIRV(
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            List<String> desempate) {

        Set<String> activos = new LinkedHashSet<>(proyectos);

        if (activos.isEmpty()) {
            throw new IllegalArgumentException("No hay proyectos");
        }

        while (activos.size() > 1) {

            Map<String, Integer> conteo = new HashMap<>();

            for (String proyecto : activos) {
                conteo.put(proyecto, 0);
            }

            // Cada papeleta aporta un voto a su primera opcion activa
            for (List<String> papeleta : papeletas.values()) {

                for (String proyecto : papeleta) {

                    if (activos.contains(proyecto)) {
                        conteo.merge(proyecto, 1, Integer::sum);
                        break;
                    }
                }
            }

            // Comprobamos si algun proyecto tiene mayoria absoluta
            for (String proyecto : activos) {

                if (conteo.get(proyecto) > papeletas.size() / 2) {
                    return proyecto;
                }
            }

            String eliminado = null;
            int minVotos = Integer.MAX_VALUE;

            // En caso de empate eliminamos al ultimo segun tau
            for (String proyecto : desempate) {

                if (activos.contains(proyecto)) {

                    int votos = conteo.get(proyecto);

                    if (votos <= minVotos) {
                        minVotos = votos;
                        eliminado = proyecto;
                    }
                }
            }

            if (eliminado == null) {
                throw new IllegalArgumentException("Desempate invalido");
            }

            activos.remove(eliminado);
        }

        // Si solo queda un proyecto, es el ganador
        return activos.iterator().next();
    }

    // Aprobacion: cada votante puede apoyar varios proyectos y cada proyecto aprobado recibe un punto
    public static String calcularAprobacion(
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            List<String> desempate) {

        Map<String, Integer> puntuaciones = new HashMap<>();

        for (String proyecto : proyectos) {
            puntuaciones.put(proyecto, 0);
        }

        // Contamos un punto por cada proyecto aprobado por el votante
        for (List<String> papeleta : papeletas.values()) {

            Set<String> aprobados = new HashSet<>(papeleta);

            for (String proyecto : aprobados) {

                if (puntuaciones.containsKey(proyecto)) {
                    puntuaciones.merge(proyecto, 1, Integer::sum);
                }
            }
        }

        return elegirMayorPuntuacion(puntuaciones, desempate);
    }

    // Dictadura: el ganador es la primera opcion del dictador
    public static String calcularDictadura(
            Map<String, List<String>> papeletas,
            List<String> proyectos) {

        // Fijamos el dictador antes de realizar la eleccion
        String dictador = "votante1";

        List<String> papeleta = papeletas.get(dictador);

        if (papeleta == null || papeleta.isEmpty()) {
            throw new IllegalArgumentException(
                    "El dictador no tiene una papeleta valida");
        }

        String ganador = papeleta.get(0);

        if (!proyectos.contains(ganador)) {
            throw new IllegalArgumentException(
                    "El proyecto del dictador no es valido");
        }

        return ganador;
    }

    // Kemeny: el ganador es el primer proyecto del orden optimo
    public static String calcularKemeny(
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            List<String> desempate) {

        return calcularOrdenKemeny(papeletas, proyectos, desempate).get(0);
    }

    // Calcula el orden optimo de Kemeny mediante programacion dinamica
    public static List<String> calcularOrdenKemeny(
            Map<String, List<String>> papeletas,
            List<String> proyectos,
            List<String> desempate) {

        int m = proyectos.size();

        if (m == 0 || m > 20) {
            throw new IllegalArgumentException(
                    "Kemeny requiere entre 1 y 20 proyectos");
        }

        // Ordenamos los proyectos segun la prioridad de desempate tau
        List<String> orden = new ArrayList<>();

        for (String proyecto : desempate) {
            if (proyectos.contains(proyecto)) {
                orden.add(proyecto);
            }
        }

        if (orden.size() != m || new HashSet<>(orden).size() != m) {
            throw new IllegalArgumentException("Desempate invalido");
        }

        // M[a][b] indica cuantos votantes prefieren a frente a b
        int[][] M = new int[m][m];

        for (List<String> papeleta : papeletas.values()) {

            for (int a = 0; a < m; a++) {

                for (int b = 0; b < m; b++) {

                    if (a != b &&
                            papeleta.indexOf(orden.get(a)) <
                            papeleta.indexOf(orden.get(b))) {

                        M[a][b]++;
                    }
                }
            }
        }

        // Cada mascara binaria representa un subconjunto de proyectos
        int totalSubconjuntos = 1 << m;

        // dp guarda la mejor puntuacion posible para cada subconjunto
        long[] dp = new long[totalSubconjuntos];

        // primero guarda el primer proyecto del orden optimo
        int[] primero = new int[totalSubconjuntos];

        // El subconjunto vacio tiene puntuacion cero
        dp[0] = 0;

        // Resolvemos todos los subconjuntos reutilizando resultados anteriores
        for (int mascara = 1; mascara < totalSubconjuntos; mascara++) {

            long mejorPuntuacion = Long.MIN_VALUE;

            // Probamos cada proyecto del subconjunto como primera opcion
            for (int a = 0; a < m; a++) {

                if ((mascara & (1 << a)) == 0) {
                    continue;
                }

                // Quitamos el proyecto a del subconjunto actual
                int resto = mascara ^ (1 << a);

                long puntuacion = dp[resto];

                // Sumamos el apoyo de a frente a los proyectos restantes
                for (int b = 0; b < m; b++) {

                    if ((resto & (1 << b)) != 0) {
                        puntuacion += M[a][b];
                    }
                }

                // Usamos '>' estricto para respetar el desempate tau
                if (puntuacion > mejorPuntuacion) {
                    mejorPuntuacion = puntuacion;
                    primero[mascara] = a;
                }
            }

            dp[mascara] = mejorPuntuacion;
        }

        // Reconstruimos el orden optimo desde el conjunto completo
        List<String> resultado = new ArrayList<>();

        int mascara = totalSubconjuntos - 1;

        while (mascara != 0) {

            int a = primero[mascara];

            resultado.add(orden.get(a));

            mascara ^= 1 << a;
        }

        return resultado;
    }

    // Metodo auxiliar comun para elegir el ganador aplicando el desempate tau
    private static String elegirMayorPuntuacion(
            Map<String, Integer> puntuaciones,
            List<String> desempate) {

        String ganador = null;
        int maxPuntos = Integer.MIN_VALUE;

        for (String proyecto : desempate) {
            // Ignoramos proyectos que no participan en la eleccion actual
            if (!puntuaciones.containsKey(proyecto)) {
                continue;
            }

            int puntos = puntuaciones.get(proyecto);
            // Usamos '>' estricto para mantener la prioridad de desempate en caso de empate
            if (puntos > maxPuntos) {
                ganador = proyecto;
                maxPuntos = puntos;
            }
        }

        if (ganador == null) {
            throw new IllegalArgumentException(
                    "No hay proyectos validos para elegir");
        }

        return ganador;
    }

}