package votacion;

import java.util.*;

public class PerfilesExperimentales {

    public static final List<Integer> NUMEROS_VOTANTES =
            List.of(5, 25, 101);

    public static final List<Integer> NUMEROS_PROYECTOS =
            List.of(3, 5, 10);

    public static final List<String> MODELOS =
            List.of("imparcial", "mallows03", "mallows07", "unimodal");

    public static final int SEMILLA_INICIAL = 1001;
    public static final int SEMILLA_FINAL = 1020;

    // Datos completos de un perfil, independientes de la regla electoral
    public record Perfil(
            String id,
            long semilla,
            String modelo,
            List<String> censo,
            List<String> proyectos,
            List<String> centro,
            Map<String, List<String>> preferencias,
            Map<String, Map<String, Double>> utilidades,
            Map<String, List<String>> aprobaciones,
            double distanciaKendallNormalizada) {

        public List<String> desempate() {
            return proyectos;
        }
    }

    // Genera un perfil experimental reproducible
    public static Perfil generar(
            int n, int m, String modelo, long semilla) {

        if (n < 1 || m < 2 || m > 10 || !MODELOS.contains(modelo)) {
            throw new IllegalArgumentException("Configuracion invalida");
        }

        String id = "n" + n + "_m" + m
                + "_" + modelo + "_s" + semilla;

        List<String> censo = new ArrayList<>();
        List<String> proyectos = new ArrayList<>();

        for (int i = 1; i <= n; i++) {
            censo.add("votante" + i);
        }

        for (int i = 1; i <= m; i++) {
            proyectos.add(String.format(Locale.ROOT, "proyecto%02d", i));
        }

        // Centro comun para todos los votantes de un perfil Mallows
        List<String> centro = List.of();

        if (modelo.startsWith("mallows")) {

            Random aleatorioCentro = new Random(
                    derivarSemilla(semilla, n, m, modelo, "centro", 0));

            centro = ModelosPreferencias.imparcial(
                    proyectos, aleatorioCentro);
        }

        Map<String, List<String>> preferencias = new LinkedHashMap<>();

        Map<String, Map<String, Double>> utilidades =
                new LinkedHashMap<>();

        Map<String, List<String>> aprobaciones = new LinkedHashMap<>();

        long distanciaTotal = 0;

        for (int i = 0; i < n; i++) {

            String votante = censo.get(i);

            // Flujo aleatorio independiente para las preferencias
            Random aleatorioPreferencias = new Random(
                    derivarSemilla(semilla, n, m, modelo,
                            "preferencias", i + 1));

            List<String> orden = switch (modelo) {

                case "imparcial" ->
                        ModelosPreferencias.imparcial(
                                proyectos, aleatorioPreferencias);

                case "mallows03" ->
                        ModelosPreferencias.mallows(
                                centro, 0.3, aleatorioPreferencias);

                case "mallows07" ->
                        ModelosPreferencias.mallows(
                                centro, 0.7, aleatorioPreferencias);

                case "unimodal" ->
                        ModelosPreferencias.unimodal(
                                proyectos, aleatorioPreferencias);

                default -> throw new IllegalArgumentException(
                        "Modelo desconocido: " + modelo);
            };

            preferencias.put(votante, List.copyOf(orden));

            // Flujo independiente para las utilidades cardinales
            Random aleatorioUtilidades = new Random(
                    derivarSemilla(semilla, n, m, modelo,
                            "utilidades", i + 1));

            Map<String, Double> valores =
                    MetricasElectorales.generarUtilidades(
                            orden, aleatorioUtilidades);

            utilidades.put(votante,
                    Collections.unmodifiableMap(valores));

            // Aprobaciones sinceras segun el umbral de la memoria
            List<String> aprobados = new ArrayList<>();

            for (String proyecto : orden) {

                if (valores.get(proyecto) >= 0.5) {
                    aprobados.add(proyecto);
                }
            }

            aprobaciones.put(votante, List.copyOf(aprobados));

            if (!centro.isEmpty()) {

                distanciaTotal += ModelosPreferencias.distanciaKendall(
                        orden, centro);
            }
        }

        // Distancia media normalizada por el numero de pares
        double distanciaNormalizada = Double.NaN;

        if (!centro.isEmpty()) {

            double numeroPares = m * (m - 1) / 2.0;

            distanciaNormalizada =
                    distanciaTotal / (n * numeroPares);
        }

        return new Perfil(
                id,
                semilla,
                modelo,
                List.copyOf(censo),
                List.copyOf(proyectos),
                List.copyOf(centro),
                Collections.unmodifiableMap(preferencias),
                Collections.unmodifiableMap(utilidades),
                Collections.unmodifiableMap(aprobaciones),
                distanciaNormalizada);
    }

    // Deriva semillas independientes por escenario, flujo y votante
    public static long derivarSemilla(
            long semilla,
            int n,
            int m,
            String modelo,
            String flujo,
            int votante) {

        long clave = mezclar(semilla);

        clave = mezclar(clave ^ n);
        clave = mezclar(clave ^ m);
        clave = mezclar(clave ^ modelo.hashCode());
        clave = mezclar(clave ^ flujo.hashCode());
        clave = mezclar(clave ^ votante);

        return clave;
    }

    // Mezcla los bits para separar los flujos aleatorios
    private static long mezclar(long valor) {

        valor = (valor ^ (valor >>> 30))
                * 0xBF58476D1CE4E5B9L;

        valor = (valor ^ (valor >>> 27))
                * 0x94D049BB133111EBL;

        return valor ^ (valor >>> 31);
    }
}