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
    private Map<String, List<String>> papeletasSinceras;
    private boolean preparado = false;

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

        // Generamos las papeletas sinceras segun la regla electoral
        papeletasSinceras.clear();

        for (int i = 0; i < censo.size(); i++) {

            String votante = censo.get(i);
            List<String> preferencia = preferencias.get(votante);

            if ("aprobacion".equalsIgnoreCase(regla)) {

                // Semilla reproducible e independiente para cada votante
                Random aleatorio = new Random(
                        semilla ^ (0x9E3779B97F4A7C15L * (i + 1)));

                papeletasSinceras.put(votante,
                        generarAprobaciones(preferencia, aleatorio));

            } else if ("pluralidad".equalsIgnoreCase(regla)) {

                // En pluralidad solo se necesita la primera opcion
                papeletasSinceras.put(votante,
                        List.of(preferencia.get(0)));

            } else {

                // Las demas reglas utilizan el orden completo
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

            // 2. Enviar configuracion y perfil sincero a UrnaElectoral
            execLinkedOp("out-urna", "configurarUrna",
                    idEleccion, regla, new ArrayList<>(censo),
                    new ArrayList<>(proyectos), new ArrayList<>(desempate),
                    new LinkedHashMap<>(papeletasSinceras), semilla);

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

    // Genera aprobaciones a partir de utilidades cardinales normalizadas
    private List<String> generarAprobaciones(
            List<String> preferencia,
            Random aleatorio) {

        List<String> aprobados = new ArrayList<>();
        int m = preferencia.size();

        if (m == 1) {
            return List.of(preferencia.get(0));
        }

        // Generamos incrementos positivos con distribucion exponencial
        double[] incrementos = new double[m - 1];
        double suma = 0;

        for (int i = 0; i < incrementos.length; i++) {

            double u;

            do {
                u = aleatorio.nextDouble();
            } while (u == 0);

            incrementos[i] = -Math.log1p(-u);
            suma += incrementos[i];
        }

        // Normalizamos las utilidades entre uno y cero
        double restante = suma;

        for (int i = 0; i < m; i++) {

            double utilidad = (i == m - 1) ? 0 : restante / suma;

            // Umbral de aprobacion definido en la memoria
            if (utilidad >= 0.5) {
                aprobados.add(preferencia.get(i));
            }

            if (i < incrementos.length) {
                restante -= incrementos[i];
            }
        }

        return aprobados;
    }

    // Cada agente puede recuperar unicamente su propia papeleta sincera
    @OPERATION
    void obtenerMiPapeletaSincera(OpFeedbackParam<Object[]> papeletaOut) {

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
    }
}