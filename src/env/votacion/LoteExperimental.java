package votacion;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class LoteExperimental {

    public static final List<String> REGLAS = List.of(
            "pluralidad", "borda", "copeland", "kemeny",
            "irv", "aprobacion", "dictadura");

    public record Tarea(
            String id,
            String perfilId,
            String regla,
            int n,
            int m,
            String esperado) {}

    // Catalogo de experimentos sinceros para un mismo electorado
    public static List<Tarea> generar(int n) {

        if (!PerfilesExperimentales.NUMEROS_VOTANTES.contains(n)) {
            throw new IllegalArgumentException("Numero de votantes invalido: " + n);
        }

        List<Tarea> tareas = new ArrayList<>();

        for (int m : PerfilesExperimentales.NUMEROS_PROYECTOS) {
            for (String modelo : PerfilesExperimentales.MODELOS) {
                for (int semilla = PerfilesExperimentales.SEMILLA_INICIAL;
                        semilla <= PerfilesExperimentales.SEMILLA_FINAL;
                        semilla++) {

                    String perfilId = "n" + n + "_m" + m
                            + "_" + modelo + "_s" + semilla;

                    for (String regla : REGLAS) {

                        String id = "exp_lote_" + perfilId
                                + "_" + regla + "_sincera";

                        tareas.add(new Tarea(
                                id, perfilId, regla, n, m, ""));
                    }
                }
            }
        }

        return List.copyOf(tareas);
    }

    // Dos elecciones con ganadores diferentes, calculados desde los perfiles
    public static List<Tarea> prueba() {
        return List.of(
                new Tarea("prueba_lote_1", "n5_m3_imparcial_s1001",
                        "pluralidad", 5, 3, "proyecto03"),
                new Tarea("prueba_lote_2", "n5_m3_imparcial_s1002",
                        "pluralidad", 5, 3, "proyecto02"));
    }

    // Seleccionar solo ejecuciones pendientes, con un limite opcional
    public static List<Tarea> seleccionar(
            List<Tarea> catalogo,
            Path carpeta,
            boolean reanudar,
            int limite) throws IOException {

        if (limite < 0) {
            throw new IllegalArgumentException("Limite invalido");
        }

        List<Tarea> pendientes = new ArrayList<>();

        for (Tarea tarea : catalogo) {

            if (reanudar && registroValido(
                    carpeta.resolve(tarea.id() + ".csv"), tarea, true)) {
                continue;
            }

            pendientes.add(tarea);

            if (limite > 0 && pendientes.size() == limite) {
                break;
            }
        }

        return List.copyOf(pendientes);
    }

    // Comprobar el CSV completo antes de certificar o reanudar una ejecucion
    public static boolean registroValido(
            Path archivo, Tarea tarea, boolean exigirMarca) throws IOException {

        if (!Files.isRegularFile(archivo)) {
            return false;
        }

        Set<String> censo = new HashSet<>();

        for (int i = 1; i <= tarea.n(); i++) {
            censo.add("votante" + i);
        }

        Set<String> votos = new HashSet<>();
        Set<String> acuses = new HashSet<>();
        Set<String> confirmaciones = new HashSet<>();

        int convocatorias = 0;
        int resultados = 0;
        int aperturas = 0;
        int cierres = 0;
        int recuentos = 0;
        int solicitudes = 0;
        int finalizaciones = 0;
        int marcas = 0;

        String ganador = "";
        String referencia = "";
        String ultimoEvento = "";

        String semilla = tarea.perfilId().substring(
                tarea.perfilId().lastIndexOf("_s") + 2);

        Set<String> configuracionEsperada = Set.of(
                "perfil_id=" + tarea.perfilId(),
                "regla=" + tarea.regla(),
                "n=" + tarea.n(),
                "m=" + tarea.m());

        try (BufferedReader lector = Files.newBufferedReader(
                archivo, StandardCharsets.UTF_8)) {

            if (!("ejecucion_id,semilla,configuracion,tiempo_ciclo,"
                    + "agente,evento,metrica,valor").equals(lector.readLine())) {
                return false;
            }

            String linea;

            while ((linea = lector.readLine()) != null) {

                String[] campos = linea.split(",", -1);

                if (campos.length != 8
                        || !tarea.id().equals(campos[0])
                        || !semilla.equals(campos[1])
                        || !Arrays.asList(campos[2].split(";"))
                                .containsAll(configuracionEsperada)) {
                    return false;
                }

                String agente = campos[4];
                String evento = campos[5];
                String metrica = campos[6];
                String valor = campos[7];

                ultimoEvento = evento;

                switch (evento) {

                    case "operacion_solicitud" -> solicitudes++;
                    case "operacion_finalizacion" -> finalizaciones++;
                    case "urna_abierta" -> aperturas++;
                    case "recuento_completado" -> recuentos++;

                    case "mensaje_convocatoria" -> {
                        if (!"secretario".equals(agente)) return false;
                        convocatorias++;
                    }

                    case "mensaje_resultado" -> {
                        if (!"secretario".equals(agente)) return false;
                        resultados++;
                    }

                    case "mensaje_recepcion_confirmada" -> {
                        if (!acuses.add(agente)) return false;
                    }

                    case "voto_aceptado" -> {
                        if (!votos.add(agente)) return false;
                    }

                    case "mensaje_resultado_confirmado" -> {
                        if (!confirmaciones.add(agente)) return false;
                    }

                    case "urna_cerrada" -> {
                        cierres++;
                        if (!"ganador".equals(metrica)) return false;
                        ganador = valor;
                    }

                    case "referencia_sincera" -> {
                        if ("ganador".equals(metrica)) {
                            if (!referencia.isEmpty()) return false;
                            referencia = valor;
                        }
                    }

                    case "ejecucion_completada" -> {
                        if (!"secretario".equals(agente)
                                || !"votantes_confirmados".equals(metrica)
                                || !Integer.toString(tarea.n()).equals(valor)) {
                            return false;
                        }
                        marcas++;
                    }

                    case "voto_rechazado", "eleccion_incompleta",
                         "permiso_denegado", "cierre_rechazado" -> {
                        return false;
                    }

                    default -> {
                        // Las metricas adicionales se conservan en el CSV
                    }
                }
            }
        }

        boolean ganadorValido = false;

        for (int i = 1; i <= tarea.m(); i++) {
            if (String.format(Locale.ROOT, "proyecto%02d", i).equals(ganador)) {
                ganadorValido = true;
            }
        }

        return aperturas == 1
                && cierres == 1
                && recuentos == 1
                && solicitudes == 4 * tarea.n() + 3
                && finalizaciones == solicitudes
                && convocatorias == tarea.n()
                && resultados == tarea.n()
                && votos.equals(censo)
                && acuses.equals(censo)
                && confirmaciones.equals(censo)
                && ganadorValido
                && ganador.equals(referencia)
                && (tarea.esperado().isEmpty() || ganador.equals(tarea.esperado()))
                && (exigirMarca
                        ? marcas == 1 && "ejecucion_completada".equals(ultimoEvento)
                        : marcas == 0);
    }
}
