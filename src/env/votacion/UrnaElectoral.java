package votacion;

import cartago.*;
import java.util.*;

@ARTIFACT_INFO(
    outports = {
        @OUTPORT(name = "out-recolector")
    }
)
public class UrnaElectoral extends Artifact {

    private String idEleccion;
    private String regla;
    private List<String> censo;
    private List<String> proyectos;
    private List<String> desempate;
    private Map<String, List<String>> perfilSincero;
    private Map<String, List<String>> papeletas;

    private String estado; // INACTIVA, CONFIGURADA, ABIERTA, CERRADA, INCOMPLETA
    private String resultadoOficial;
    private long horaLimiteMs;

    void init() {
        censo = new ArrayList<>();
        proyectos = new ArrayList<>();
        desempate = new ArrayList<>();
        perfilSincero = new LinkedHashMap<>();
        papeletas = new LinkedHashMap<>();
        estado = "INACTIVA";
        resultadoOficial = "ninguno";

        defineObsProperty("estado_urna", estado);
        defineObsProperty("votos_recibidos", 0);
        defineObsProperty("total_votantes", 0);
        defineObsProperty("resultado_oficial", resultadoOficial);
    }

    // Operacion enlazada: llamada por GeneradorPerfiles
    @LINK
    void configurarUrna(
            String id,
            String reglaElegida,
            List<String> listaCenso,
            List<String> listaProyectos,
            List<String> listaDesempate,
            Map<String, List<String>> perfilInicial) {

        this.idEleccion = id;
        this.regla = reglaElegida;
        this.censo = new ArrayList<>(listaCenso);
        this.proyectos = new ArrayList<>(listaProyectos);
        this.desempate = new ArrayList<>(listaDesempate);
        this.perfilSincero = new LinkedHashMap<>(perfilInicial);
        this.papeletas.clear();

        this.estado = "CONFIGURADA";
        this.resultadoOficial = "ninguno";

        getObsProperty("estado_urna").updateValue(estado);
        getObsProperty("votos_recibidos").updateValue(0);
        getObsProperty("total_votantes").updateValue(censo.size());
        getObsProperty("resultado_oficial").updateValue(resultadoOficial);

        registrar("urna", "urna_configurada", "estado", estado);
    }

    // Solo el secretario puede abrir la urna
    @OPERATION
    void abrirUrna(int plazoMs, OpFeedbackParam<String> respuesta) {
        String agente = getCurrentOpAgentId().getAgentName();
        if (!"secretario".equals(agente)) {
            registrar(agente, "permiso_denegado", "accion", "abrirUrna");
            respuesta.set("rechazado:no_autorizado");
            return;
        }
        if (!"CONFIGURADA".equals(estado)) {
            respuesta.set("rechazado:estado_invalido");
            return;
        }

        this.horaLimiteMs = System.currentTimeMillis() + plazoMs;
        this.estado = "ABIERTA";
        getObsProperty("estado_urna").updateValue(estado);

        registrar(agente, "urna_abierta", "plazo_ms", String.valueOf(plazoMs));
        respuesta.set("ok");
    }

    // Solo votantes del censo pueden depositar una unica papeleta mientras este abierta
    @OPERATION
    void depositarVoto(Object[] papeletaRaw, OpFeedbackParam<String> respuesta) {
        String agente = getCurrentOpAgentId().getAgentName();

        if (!censo.contains(agente)) {
            registrar(agente, "permiso_denegado", "accion", "depositarVoto");
            respuesta.set("rechazado:no_autorizado");
            return;
        }
        if (!"ABIERTA".equals(estado)) {
            registrar(agente, "voto_rechazado", "motivo", "urna_no_abierta");
            respuesta.set("rechazado:urna_no_abierta");
            return;
        }
        if (System.currentTimeMillis() > horaLimiteMs) {
            registrar(agente, "voto_rechazado", "motivo", "plazo_vencido");
            respuesta.set("rechazado:plazo_vencido");
            return;
        }
        if (papeletas.containsKey(agente)) {
            registrar(agente, "voto_rechazado", "motivo", "voto_duplicado");
            respuesta.set("rechazado:voto_duplicado");
            return;
        }

        // Convertimos la lista recibida de Jason y validamos su formato
        List<String> papeleta = new ArrayList<>();
        for (Object elem : papeletaRaw) {
            papeleta.add(elem.toString().replace("\"", ""));
        }

        Set<String> unicos = new HashSet<>(papeleta);

        // Comprobamos que no haya proyectos repetidos ni desconocidos
        boolean subconjuntoValido =
                unicos.size() == papeleta.size()
                && proyectos.containsAll(unicos);

        // Un orden completo debe contener todos los proyectos
        boolean ordenCompleto =
                subconjuntoValido && papeleta.size() == proyectos.size();

        // Validamos el formato segun la regla electoral
        boolean formatoValido = switch (regla.toLowerCase(Locale.ROOT)) {

            case "aprobacion" -> subconjuntoValido;

            case "pluralidad" ->
                    subconjuntoValido && (papeleta.size() == 1 || ordenCompleto);

            default -> ordenCompleto;
        };

        if (!formatoValido) {
            registrar(agente, "voto_rechazado", "motivo", "formato_invalido");
            respuesta.set("rechazado:formato_invalido");
            return;
        }

        // En pluralidad conservamos unicamente la primera opcion
        if ("pluralidad".equalsIgnoreCase(regla)) {
            papeleta = new ArrayList<>(List.of(papeleta.get(0)));
        }

        papeletas.put(agente, papeleta);
        getObsProperty("votos_recibidos").updateValue(papeletas.size());

        registrar(agente, "voto_aceptado", "votos_totales", String.valueOf(papeletas.size()));
        respuesta.set("aceptado");
    }

    // Solo el secretario puede cerrar la urna
    @OPERATION
    void cerrarUrna(OpFeedbackParam<String> estadoFinal, OpFeedbackParam<String> resultadoOut) {
        String agente = getCurrentOpAgentId().getAgentName();
        if (!"secretario".equals(agente)) {
            registrar(agente, "permiso_denegado", "accion", "cerrarUrna");
            estadoFinal.set("rechazado:no_autorizado");
            resultadoOut.set("ninguno");
            return;
        }
        if (!"ABIERTA".equals(estado)) {
            estadoFinal.set("rechazado:urna_no_abierta");
            resultadoOut.set(resultadoOficial);
            return;
        }

        // Si estan todos los votos, cerramos y hacemos el recuento
        if (papeletas.size() == censo.size()) {
            long inicioNs = System.nanoTime();
            String ganador = ReglasVotacion.calcularGanador(regla, papeletas, proyectos, desempate);
            long duracionNs = System.nanoTime() - inicioNs;

            this.estado = "CERRADA";
            this.resultadoOficial = ganador;
            getObsProperty("estado_urna").updateValue(estado);
            getObsProperty("resultado_oficial").updateValue(resultadoOficial);

            registrar(agente, "recuento_completado", "duracion_ns", String.valueOf(duracionNs));
            registrar(agente, "urna_cerrada", "ganador", ganador);

            estadoFinal.set("cerrada");
            resultadoOut.set(ganador);
            return;
        }

        // Si faltan votos y ya vencio el plazo -> eleccion INCOMPLETA
        if (System.currentTimeMillis() >= horaLimiteMs) {
            this.estado = "INCOMPLETA";
            this.resultadoOficial = "ninguno";
            getObsProperty("estado_urna").updateValue(estado);
            getObsProperty("resultado_oficial").updateValue(resultadoOficial);

            registrar(agente, "eleccion_incompleta", "votos_recibidos", String.valueOf(papeletas.size()));
            estadoFinal.set("incompleta");
            resultadoOut.set("plazo_vencido");
            return;
        }

        // Si faltan votos y aun no vence el plazo -> rechazar cierre prematuro
        registrar(agente, "cierre_rechazado", "motivo", "faltan_votos");
        estadoFinal.set("rechazado:faltan_votos");
        resultadoOut.set("ninguno");
    }

    // Metodo auxiliar para enviar eventos al Recolector sin repetir try/catch
    private void registrar(String agente, String evento, String metrica, String valor) {
        try {
            execLinkedOp("out-recolector", "registrarEvento", agente, evento, metrica, valor);
        } catch (Exception e) {
            System.err.println("[UrnaElectoral] Error registrando evento: " + e.getMessage());
        }
    }
}