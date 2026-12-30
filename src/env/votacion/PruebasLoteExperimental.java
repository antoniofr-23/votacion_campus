package votacion;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class PruebasLoteExperimental {

    public static void main(String[] args) throws Exception {

        Set<String> ids = new HashSet<>();

        for (int n : PerfilesExperimentales.NUMEROS_VOTANTES) {

            List<LoteExperimental.Tarea> tareas =
                    LoteExperimental.generar(n);

            comprobar("Catalogo de " + n + " votantes",
                    tareas.size() == 1680
                    && tareas.stream().allMatch(t -> t.n() == n));

            for (LoteExperimental.Tarea tarea : tareas) {
                if (!ids.add(tarea.id())) {
                    throw new AssertionError("ID duplicado: " + tarea.id());
                }
            }
        }

        comprobar("5040 identificadores unicos", ids.size() == 5040);

        comprobar("Catalogo determinista",
                LoteExperimental.generar(5).equals(LoteExperimental.generar(5)));

        List<LoteExperimental.Tarea> prueba = LoteExperimental.prueba();

        comprobar("Dos pruebas con distintos ganadores",
                prueba.size() == 2
                && !prueba.get(0).esperado().equals(prueba.get(1).esperado()));

        Path carpeta = Files.createTempDirectory("pruebas_lote_");

        try {

            LoteExperimental.Tarea tarea = prueba.getFirst();
            Path archivo = carpeta.resolve(tarea.id() + ".csv");

            comprobar("No omitir una ejecucion inexistente",
                    LoteExperimental.seleccionar(prueba, carpeta, true, 0)
                            .equals(prueba));

            List<String> filas = registroDePrueba(tarea);

            Files.write(archivo, filas, StandardCharsets.UTF_8);

            comprobar("Registro completo sin marca final",
                    LoteExperimental.registroValido(archivo, tarea, false)
                    && !LoteExperimental.registroValido(archivo, tarea, true));

            filas.add(fila(tarea, "secretario",
                    "ejecucion_completada", "votantes_confirmados", "5"));

            Files.write(archivo, filas, StandardCharsets.UTF_8);

            comprobar("Registro certificado valido",
                    LoteExperimental.registroValido(archivo, tarea, true));

            comprobar("Reanudar solo pendientes",
                    LoteExperimental.seleccionar(prueba, carpeta, true, 0)
                            .equals(List.of(prueba.getLast())));

            comprobar("Limite y ejecucion forzada",
                    LoteExperimental.seleccionar(prueba, carpeta, false, 1)
                            .equals(List.of(tarea)));

            List<String> sinConfirmacion = new ArrayList<>(filas);
            sinConfirmacion.removeIf(f -> f.contains(
                    ",votante3,mensaje_resultado_confirmado,"));

            Files.write(archivo, sinConfirmacion, StandardCharsets.UTF_8);

            comprobar("Rechazo de registro sin una confirmacion",
                    !LoteExperimental.registroValido(archivo, tarea, true));

            List<String> mezclado = new ArrayList<>(filas);
            mezclado.set(1, mezclado.get(1).replace(
                    tarea.id() + ",", "otra_eleccion,"));

            Files.write(archivo, mezclado, StandardCharsets.UTF_8);

            comprobar("Rechazo de eventos de otra eleccion",
                    !LoteExperimental.registroValido(archivo, tarea, true));

            List<String> ganadorErroneo = new ArrayList<>(filas);
            ganadorErroneo.replaceAll(f -> f.contains(",urna_cerrada,ganador,")
                    ? f.replace("proyecto03", "proyecto01") : f);

            Files.write(archivo, ganadorErroneo, StandardCharsets.UTF_8);

            comprobar("Rechazo de ganador distinto de la referencia",
                    !LoteExperimental.registroValido(archivo, tarea, true));

        } finally {

            try (var archivos = Files.list(carpeta)) {
                for (Path archivo : archivos.toList()) {
                    Files.deleteIfExists(archivo);
                }
            }

            Files.deleteIfExists(carpeta);
        }

        System.out.println("Todas las pruebas de lotes han pasado correctamente.");
    }

    private static List<String> registroDePrueba(LoteExperimental.Tarea tarea) {

        List<String> filas = new ArrayList<>();

        filas.add("ejecucion_id,semilla,configuracion,tiempo_ciclo,agente,evento,metrica,valor");

        filas.add(fila(tarea, "secretario", "urna_abierta", "plazo_ms", "10000"));

        for (int i = 0; i < 4 * tarea.n() + 3; i++) {

            filas.add(fila(tarea, "secretario", "operacion_solicitud", "op", "1"));
            filas.add(fila(tarea, "secretario", "operacion_finalizacion", "op", "1"));
        }

        for (int i = 1; i <= tarea.n(); i++) {

            String votante = "votante" + i;

            filas.add(fila(tarea, "secretario", "mensaje_convocatoria", "bytes_utf8", "100"));
            filas.add(fila(tarea, votante, "mensaje_recepcion_confirmada", "bytes_utf8", "100"));
            filas.add(fila(tarea, votante, "voto_aceptado", "votos_totales", Integer.toString(i)));
        }

        filas.add(fila(tarea, "secretario", "recuento_completado", "duracion_ns", "1000"));
        filas.add(fila(tarea, "secretario", "urna_cerrada", "ganador", tarea.esperado()));
        filas.add(fila(tarea, "secretario", "referencia_sincera", "ganador", tarea.esperado()));

        for (int i = 1; i <= tarea.n(); i++) {
            filas.add(fila(tarea, "secretario", "mensaje_resultado", "bytes_utf8", "100"));
            filas.add(fila(tarea, "votante" + i, "mensaje_resultado_confirmado", "bytes_utf8", "100"));
        }

        return filas;
    }

    private static String fila(
            LoteExperimental.Tarea tarea, String agente,
            String evento, String metrica, String valor) {

        return tarea.id() + ",1001,perfil_id=" + tarea.perfilId()
                + ";regla=" + tarea.regla()
                + ";n=" + tarea.n()
                + ";m=" + tarea.m()
                + ",0," + agente + "," + evento + "," + metrica + "," + valor;
    }

    private static void comprobar(String nombre, boolean condicion) {

        if (!condicion) {
            throw new AssertionError(nombre);
        }

        System.out.println("[PASS] " + nombre);
    }
}
