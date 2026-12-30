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
    private Map<String, Map<String, Double>> utilidades =
        new LinkedHashMap<>();
    private Map<String, List<String>> papeletasSinceras;
    private boolean preparado = false;
    // Catalogo de perfiles experimentales cargado bajo demanda
    private Map<String, PerfilesExperimentales.Perfil> perfilesExperimentales;

    void init() {
        censo = new ArrayList<>();
        proyectos = new ArrayList<>();
        desempate = new ArrayList<>();
        preferencias = new LinkedHashMap<>();
        papeletasSinceras = new LinkedHashMap<>();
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

        prepararEleccionConProyectos(
                id, seed, reglaElegida, 3,
                censoOut, proyectosOut, desempateOut);
    }

    // Permite preparar los escenarios de prueba con tres o cuatro proyectos
    @OPERATION
    void prepararEleccionConProyectos(
            String id,
            long seed,
            String reglaElegida,
            int numeroProyectos,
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

        // Escenario de cuatro proyectos para diferenciar mejora y defensa
        if (numeroProyectos == 4) {

            proyectos = new ArrayList<>(proyectos);
            proyectos.add("descanso");

            desempate = new ArrayList<>(proyectos);

            // Descanso ocupa la ultima posicion de todos los votantes
            for (String votante : censo) {

                List<String> preferencia =
                        new ArrayList<>(preferencias.get(votante));

                preferencia.add("descanso");

                preferencias.put(votante, preferencia);
            }

        } else if (numeroProyectos != 3) {

            failed("El escenario requiere tres o cuatro proyectos");
            return;
        }

        // Generamos utilidades verdaderas y papeletas sinceras
        papeletasSinceras.clear();
        utilidades.clear();

        for (int i = 0; i < censo.size(); i++) {

            String votante = censo.get(i);
            List<String> preferencia = preferencias.get(votante);

            // Misma semilla de utilidades independientemente de la regla
            Random aleatorio = new Random(
                    semilla ^ (0x9E3779B97F4A7C15L * (i + 1)));

            Map<String, Double> valores =
                    MetricasElectorales.generarUtilidades(preferencia, aleatorio);

            utilidades.put(votante, valores);

            if ("aprobacion".equalsIgnoreCase(regla)) {

                List<String> aprobados = new ArrayList<>();

                for (String proyecto : preferencia) {

                    if (valores.get(proyecto) >= 0.5) {
                        aprobados.add(proyecto);
                    }
                }

                papeletasSinceras.put(votante, aprobados);

            } else if ("pluralidad".equalsIgnoreCase(regla)) {

                papeletasSinceras.put(votante,
                        List.of(preferencia.get(0)));

            } else {

                papeletasSinceras.put(votante,
                        new ArrayList<>(preferencia));
            }
        }

        preparado = true;

        try {
            // 1. Iniciar registro en Recolector
            execLinkedOp("out-recolector", "iniciarEjecucion",
                    idEleccion, semilla,
                    "regla=" + regla
                    + ";modelo=tabla1"
                    + ";n=" + censo.size()
                    + ";m=" + proyectos.size());

            registrarOperacion("prepararEleccionConProyectos", "solicitud");

            // 2. Enviar configuracion y perfil sincero a UrnaElectoral
            execLinkedOp("out-urna", "configurarUrna",
                    idEleccion, regla, new ArrayList<>(censo),
                    new ArrayList<>(proyectos), new ArrayList<>(desempate),
                    new LinkedHashMap<>(papeletasSinceras), semilla);
            
            // Datos privados utilizados unicamente para evaluar el resultado
            execLinkedOp("out-urna", "configurarDatosEvaluacion",
                idEleccion,
                new LinkedHashMap<>(preferencias),
                new LinkedHashMap<>(utilidades));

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
        registrarOperacion("prepararEleccionConProyectos", "finalizacion");
    }

    // Prepara una eleccion utilizando un perfil experimental guardado
    @OPERATION
    void prepararEleccionExperimental(
            String id,
            String perfilId,
            String reglaElegida,
            OpFeedbackParam<Object[]> censoOut,
            OpFeedbackParam<Object[]> proyectosOut,
            OpFeedbackParam<Object[]> desempateOut) {

        String agente = getCurrentOpAgentId().getAgentName();

        if (!"secretario".equals(agente)) {
            failed("Solo el secretario puede preparar la eleccion.");
            return;
        }

        if (!List.of("pluralidad", "borda", "copeland", "kemeny",
                "irv", "aprobacion", "dictadura").contains(reglaElegida)) {

            failed("Regla electoral invalida");
            return;
        }

        // Cargamos el catalogo una sola vez
        try {

            if (perfilesExperimentales == null) {
                perfilesExperimentales = LectorPerfiles.cargarTodos();
            }

        } catch (Exception e) {

            failed("Error al cargar los perfiles: " + e.getMessage());
            return;
        }

        PerfilesExperimentales.Perfil perfil =
                perfilesExperimentales.get(perfilId);

        if (perfil == null) {
            failed("Perfil experimental desconocido: " + perfilId);
            return;
        }

        preparado = false;

        idEleccion = id;
        semilla = perfil.semilla();
        regla = reglaElegida;

        censo = new ArrayList<>(perfil.censo());
        proyectos = new ArrayList<>(perfil.proyectos());
        desempate = new ArrayList<>(perfil.desempate());

        preferencias.clear();
        utilidades.clear();
        papeletasSinceras.clear();

        // Recuperamos las preferencias y utilidades originales
        preferencias.putAll(perfil.preferencias());
        utilidades.putAll(perfil.utilidades());

        // Adaptamos las papeletas sinceras a la regla seleccionada
        for (String votante : censo) {

            List<String> papeleta = switch (regla) {

                case "pluralidad" ->
                        List.of(preferencias.get(votante).getFirst());

                case "aprobacion" ->
                        perfil.aprobaciones().get(votante);

                default ->
                        preferencias.get(votante);
            };

            papeletasSinceras.put(votante, new ArrayList<>(papeleta));
        }

        // Semilla dependiente del escenario pero independiente de la regla
        long semillaUrna = PerfilesExperimentales.derivarSemilla(
                semilla,
                censo.size(),
                proyectos.size(),
                perfil.modelo(),
                "urna",
                0);

        try {

            execLinkedOp("out-recolector", "iniciarEjecucion",
                    idEleccion, semilla,
                    "regla=" + regla
                    + ";modelo=" + perfil.modelo()
                    + ";perfil_id=" + perfil.id()
                    + ";n=" + censo.size()
                    + ";m=" + proyectos.size()
                    + ";semilla_urna=" + semillaUrna);

            registrarOperacion(
                    "prepararEleccionExperimental", "solicitud");

            execLinkedOp("out-urna", "configurarUrna",
                    idEleccion,
                    regla,
                    new ArrayList<>(censo),
                    new ArrayList<>(proyectos),
                    new ArrayList<>(desempate),
                    new LinkedHashMap<>(papeletasSinceras),
                    semillaUrna);

            execLinkedOp("out-urna", "configurarDatosEvaluacion",
                    idEleccion,
                    new LinkedHashMap<>(preferencias),
                    new LinkedHashMap<>(utilidades));

            execLinkedOp("out-recolector", "registrarEvento",
                    agente, "eleccion_preparada",
                    "votantes", String.valueOf(censo.size()));

        } catch (Exception e) {

            failed("Error al preparar eleccion experimental: "
                    + e.getMessage());
            return;
        }

        preparado = true;

        // Solo devolvemos los datos publicos de la eleccion
        censoOut.set(censo.toArray(new Object[0]));
        proyectosOut.set(proyectos.toArray(new Object[0]));
        desempateOut.set(desempate.toArray(new Object[0]));

        registrarOperacion(
                "prepararEleccionExperimental", "finalizacion");
    }

    // Escenario presupuestario fijo de la tabla 5
    @OPERATION
    void prepararEleccionPresupuestaria(
            String id, long seed, String reglaElegida,
            OpFeedbackParam<Object[]> censoOut,
            OpFeedbackParam<Object[]> proyectosOut,
            OpFeedbackParam<Object[]> desempateOut,
            OpFeedbackParam<Object[]> costesOut,
            OpFeedbackParam<Integer> presupuestoOut) {

        String agente = getCurrentOpAgentId().getAgentName();

        if (!"secretario".equals(agente)) {
            failed("Solo el secretario puede preparar la eleccion.");
            return;
        }

        if (!"voraz".equals(reglaElegida) && !"mes".equals(reglaElegida)) {
            failed("Regla presupuestaria invalida");
            return;
        }

        preparado = false;
        idEleccion = id;
        semilla = seed;
        regla = reglaElegida;

        censo = List.of("votante1", "votante2", "votante3",
                "votante4", "votante5");

        proyectos = List.of("biblioteca", "sala_estudio", "bicicletas");

        desempate = new ArrayList<>(proyectos);

        Map<String, Integer> costes = new LinkedHashMap<>();

        costes.put("biblioteca", 40);
        costes.put("sala_estudio", 15);
        costes.put("bicicletas", 20);

        int presupuesto = 60;

        preferencias.clear();
        papeletasSinceras.clear();
        utilidades.clear();
        
        // En presupuesto las preferencias verdaderas son aprobaciones
        for (int i = 0; i < censo.size(); i++) {

            List<String> aprobados = i < 3
                    ? List.of("biblioteca", "sala_estudio")
                    : List.of("bicicletas");

            preferencias.put(censo.get(i), aprobados);
            papeletasSinceras.put(censo.get(i), aprobados);
        }

        try {

            execLinkedOp("out-recolector", "iniciarEjecucion",
                    idEleccion, semilla,
                    "regla=" + regla + ";modelo=tabla5"
                    + ";n=5;m=3;objetivo=sincera;informacion=ninguna"
                    + ";presupuesto=" + presupuesto + ";costes=" + costes
                    + ";desempate=" + desempate);

            registrarOperacion("prepararEleccionPresupuestaria", "solicitud");

            execLinkedOp("out-urna", "configurarUrnaPresupuestaria",
                    idEleccion, regla, new ArrayList<>(censo),
                    new ArrayList<>(proyectos), new ArrayList<>(desempate),
                    new LinkedHashMap<>(papeletasSinceras), semilla,
                    costes, presupuesto);

            execLinkedOp("out-recolector", "registrarEvento",
                    agente, "eleccion_preparada", "votantes",
                    String.valueOf(censo.size()));

        } catch (Exception e) {
            failed("Error al preparar presupuesto: " + e.getMessage());
            return;
        }

        preparado = true;

        censoOut.set(censo.toArray(new Object[0]));
        proyectosOut.set(proyectos.toArray(new Object[0]));
        desempateOut.set(desempate.toArray(new Object[0]));

        // Los costes siguen el mismo orden que la lista de proyectos
        costesOut.set(proyectos.stream().map(costes::get).toArray());
        presupuestoOut.set(presupuesto);
        registrarOperacion("prepararEleccionPresupuestaria", "finalizacion");
    }

    // Cada votante pide unicamente SU propia preferencia verdadera
    @OPERATION
    void obtenerMiPreferencia(OpFeedbackParam<Object[]> prefOut) {
        registrarOperacion("obtenerMiPreferencia", "solicitud");

        try {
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
        } finally {
            registrarOperacion("obtenerMiPreferencia", "finalizacion");
        }
    }

    // Cada agente puede recuperar unicamente su propia papeleta sincera
    @OPERATION
    void obtenerMiPapeletaSincera(OpFeedbackParam<Object[]> papeletaOut) {
        registrarOperacion("obtenerMiPapeletaSincera", "solicitud");

        try {

            String agente = getCurrentOpAgentId().getAgentName();

            if (!preparado) {
                failed("La eleccion aun no esta preparada.");
                return;
            }

            List<String> papeleta = papeletasSinceras.get(agente);

            if (papeleta == null) {
                failed("El agente no tiene una papeleta asignada.");
                return;
            }

            papeletaOut.set(papeleta.toArray(new Object[0]));
        } finally {
            registrarOperacion("obtenerMiPapeletaSincera", "finalizacion");
        }
    }

    // Registra las operaciones entre agentes y el generador
    private void registrarOperacion(String operacion, String fase) {

        String agente = getCurrentOpAgentId().getAgentName();

        try {

            execLinkedOp("out-recolector", "registrarEvento",
                    agente, "operacion_" + fase,
                    "generador." + operacion, "1");

        } catch (Exception e) {

            System.err.println("Error registrando operacion: " + e.getMessage());
        }
    }

}