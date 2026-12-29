package votacion;

import cartago.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class Recolector extends Artifact {

    private String ejecucionId = "sin_id";
    private long semilla = 0;
    private String configuracion = "";
    private long inicioNs = 0;
    private File archivoCsv;

    void init() {
        inicioNs = System.nanoTime();
    }

    // Operacion enlazada: llamada por GeneradorPerfiles al preparar la eleccion
    @LINK
    void iniciarEjecucion(String id, long seed, String config) {
        this.ejecucionId = id;
        this.semilla = seed;
        this.configuracion = config;
        this.inicioNs = System.nanoTime();

        File carpeta = new File("resultados");
        if (!carpeta.exists()) {
            carpeta.mkdirs();
        }
        this.archivoCsv = new File(carpeta, id + ".csv");

        // Escribimos la cabecera exigida por la memoria (Anexo A.7)
        try (PrintWriter pw = new PrintWriter(
                new OutputStreamWriter(new FileOutputStream(archivoCsv, false), StandardCharsets.UTF_8))) {
            pw.println("ejecucion_id,semilla,configuracion,tiempo_ciclo,agente,evento,metrica,valor");
        } catch (IOException e) {
            System.err.println("[Recolector] Error creando CSV: " + e.getMessage());
        }

        System.out.println("[Recolector] Registro iniciado en " + archivoCsv.getPath());
    }

    // Operacion enlazada: llamada por GeneradorPerfiles y UrnaElectoral
    @LINK
    void registrarEvento(String agente, String evento, String metrica, String valor) {
        escribirFila(agente, evento, metrica, valor);
    }

    // Registra mensajes directos con su contenido completo en UTF-8
    @OPERATION
    void registrarMensaje(
            String emisor,
            String receptor,
            String performativa,
            String id,
            String tipo,
            String contenido) {

        String canonico = emisor + "|" + receptor + "|"
                + performativa + "|" + id + "|" + contenido;

        int bytes = canonico.getBytes(StandardCharsets.UTF_8).length;

        escribirFila(emisor, "mensaje_" + tipo,
                "bytes_utf8", String.valueOf(bytes));
    }

    // Registra las metricas de la busqueda estrategica de un votante
    @OPERATION
    void registrarBusqueda(
            int candidatas,
            long tiempoNs,
            long primeraMejoraNs,
            String ganadorSincero,
            String ganadorEstrategico) {

        String agente = getCurrentOpAgentId().getAgentName();

        escribirFila(agente, "busqueda_estrategica",
                "candidatas_evaluadas", String.valueOf(candidatas));

        escribirFila(agente, "busqueda_estrategica",
                "tiempo_evaluacion_ns", String.valueOf(tiempoNs));

        escribirFila(agente, "busqueda_estrategica",
                "primera_mejora_ns", String.valueOf(primeraMejoraNs));

        escribirFila(agente, "busqueda_estrategica",
                "ganador_sincero_previsto", ganadorSincero);

        escribirFila(agente, "busqueda_estrategica",
                "ganador_estrategico_previsto", ganadorEstrategico);
    }

    private void escribirFila(String agente, String evento, String metrica, String valor) {
        long tiempoMs = (System.nanoTime() - inicioNs) / 1_000_000L;

        String fila = limpiar(ejecucionId) + ","
                + semilla + ","
                + limpiar(configuracion) + ","
                + tiempoMs + ","
                + limpiar(agente) + ","
                + limpiar(evento) + ","
                + limpiar(metrica) + ","
                + limpiar(valor);

        System.out.println("[EVENTO " + tiempoMs + "ms] " + agente + " | " + evento + " | " + metrica + "=" + valor);

        if (archivoCsv != null) {
            try (PrintWriter pw = new PrintWriter(
                    new OutputStreamWriter(new FileOutputStream(archivoCsv, true), StandardCharsets.UTF_8))) {
                pw.println(fila);
            } catch (IOException e) {
                System.err.println("[Recolector] Error escribiendo CSV: " + e.getMessage());
            }
        }
    }

    private String limpiar(String s) {
        if (s == null) return "";
        return s.replace(",", ";").replace("\n", " ").replace("\r", " ");
    }
}