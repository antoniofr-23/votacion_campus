package votacion;

import cartago.*;
import java.util.*;

@ARTIFACT_INFO(
    outports = {
        @OUTPORT(name = "out-urna"),
        @OUTPORT(name = "out-recolector")
    }
)
public class GeneradorPerfiles extends Artifact {

    private String idEleccion;
    private long semilla;
    private String regla;
    private List<String> censo;
    private List<String> proyectos;
    private List<String> desempate;
    private Map<String, List<String>> preferencias;
    private boolean preparado = false;

    void init() {
        censo = new ArrayList<>();
        proyectos = new ArrayList<>();
        desempate = new ArrayList<>();
        preferencias = new LinkedHashMap<>();
    }

    // Solo el secretario puede preparar la eleccion
    @OPERATION
    void prepararEleccion(
            String id,
            long seed,
            String reglaElegida,
            OpFeedbackParam<Object[]> censoOut,
            OpFeedbackParam<Object[]> proyectosOut,
            OpFeedbackParam<Object[]> desempateOut) {

        String agente = getCurrentOpAgentId().getAgentName();
        if (!"secretario".equals(agente)) {
            failed("Solo el secretario puede preparar la eleccion.");
            return;
        }

        this.idEleccion = id;
        this.semilla = seed;
        this.regla = reglaElegida;

        // Censo de 5 votantes
        censo = Arrays.asList("votante1", "votante2", "votante3", "votante4", "votante5");

        // Proyectos y prioridad de desempate tau (Tabla 1 de la memoria)
        proyectos = Arrays.asList("biblioteca", "bicicletas", "deporte");
        desempate = Arrays.asList("biblioteca", "bicicletas", "deporte");

        // Preferencias verdaderas de la Tabla 1
        preferencias.clear();
        preferencias.put("votante1", Arrays.asList("biblioteca", "bicicletas", "deporte"));
        preferencias.put("votante2", Arrays.asList("biblioteca", "bicicletas", "deporte"));
        preferencias.put("votante3", Arrays.asList("bicicletas", "deporte", "biblioteca"));
        preferencias.put("votante4", Arrays.asList("bicicletas", "deporte", "biblioteca"));
        preferencias.put("votante5", Arrays.asList("deporte", "bicicletas", "biblioteca"));

        preparado = true;

        try {
            // 1. Iniciar registro en Recolector
            execLinkedOp("out-recolector", "iniciarEjecucion",
                    idEleccion, semilla, "regla=" + regla + ";modelo=tabla1;n=5;m=3");

            // 2. Enviar configuracion y perfil sincero a UrnaElectoral
            execLinkedOp("out-urna", "configurarUrna",
                    idEleccion, regla, new ArrayList<>(censo),
                    new ArrayList<>(proyectos), new ArrayList<>(desempate),
                    new LinkedHashMap<>(preferencias));

            execLinkedOp("out-recolector", "registrarEvento",
                    agente, "eleccion_preparada", "votantes", String.valueOf(censo.size()));
        } catch (Exception e) {
            failed("Error al comunicar con urna o recolector: " + e.getMessage());
            return;
        }

        // Devolvemos solo datos publicos al secretario (nunca las preferencias)
        censoOut.set(censo.toArray(new Object[0]));
        proyectosOut.set(proyectos.toArray(new Object[0]));
        desempateOut.set(desempate.toArray(new Object[0]));
    }

    // Cada votante pide unicamente SU propia preferencia verdadera
    @OPERATION
    void obtenerMiPreferencia(OpFeedbackParam<Object[]> prefOut) {
        String agente = getCurrentOpAgentId().getAgentName();

        if (!preparado) {
            failed("La eleccion aun no esta preparada.");
            return;
        }

        List<String> miPref = preferencias.get(agente);
        if (miPref == null) {
            failed("El agente " + agente + " no tiene preferencias asignadas.");
            return;
        }

        prefOut.set(miPref.toArray(new Object[0]));
    }
}