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
    private Map<String, List<String>> preferenciasVerdaderas =
        new LinkedHashMap<>();

    private Map<String, Map<String, Double>> utilidadesVerdaderas =
        new LinkedHashMap<>();
    private Map<String, List<String>> papeletas;
    // Configuracion estrategica y permisos de informacion de cada votante
    private Map<String, String> objetivos;
    private Map<String, String> nivelesInformacion;

    // Sondeos anonimos almacenados para devolver la misma muestra al reintentar
    private Map<String, List<List<String>>> sondeos;

    // Semilla utilizada para reproducir los sondeos
    private long semillaEleccion;

    private String estado; // INACTIVA, CONFIGURADA, ABIERTA, CERRADA, INCOMPLETA
    private String resultadoOficial;
    private long horaLimiteMs;
    // Datos de la modalidad presupuestaria
    private Map<String, Integer> costesPresupuesto = new LinkedHashMap<>();
    private int presupuestoTotal;
    private List<String> financiadosOficiales = List.of();
    private int gastoOficial;
    private boolean ejrOficial;

    void init() {
        censo = new ArrayList<>();
        proyectos = new ArrayList<>();
        desempate = new ArrayList<>();
        perfilSincero = new LinkedHashMap<>();
        papeletas = new LinkedHashMap<>();
        objetivos = new LinkedHashMap<>();
        nivelesInformacion = new LinkedHashMap<>();
        sondeos = new LinkedHashMap<>();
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
            Map<String, List<String>> perfilInicial,
            long semilla) {

        costesPresupuesto.clear();
        presupuestoTotal = 0;
        financiadosOficiales = List.of();
        gastoOficial = 0;
        ejrOficial = false;

        this.idEleccion = id;
        this.regla = reglaElegida;
        this.censo = new ArrayList<>(listaCenso);
        this.proyectos = new ArrayList<>(listaProyectos);
        this.desempate = new ArrayList<>(listaDesempate);
        this.perfilSincero = new LinkedHashMap<>(perfilInicial);
        this.papeletas.clear();
        preferenciasVerdaderas.clear();
        utilidadesVerdaderas.clear();

        this.semillaEleccion = semilla;

        // Reiniciamos la configuracion estrategica en cada eleccion
        objetivos.clear();
        nivelesInformacion.clear();
        sondeos.clear();

        // Todos los votantes son sinceros por defecto
        for (String votante : censo) {
            objetivos.put(votante, "sincera");
            nivelesInformacion.put(votante, "ninguna");
        }

        this.estado = "CONFIGURADA";
        this.resultadoOficial = "ninguno";

        getObsProperty("estado_urna").updateValue(estado);
        getObsProperty("votos_recibidos").updateValue(0);
        getObsProperty("total_votantes").updateValue(censo.size());
        getObsProperty("resultado_oficial").updateValue(resultadoOficial);

        registrar("urna", "urna_configurada", "estado", estado);
    }

    // Recibe los datos privados necesarios para evaluar la eleccion
    @LINK
    void configurarDatosEvaluacion(
            String id,
            Map<String, List<String>> preferencias,
            Map<String, Map<String, Double>> utilidades) {

        if (!"CONFIGURADA".equals(estado)
                || !idEleccion.equals(id)
                || esPresupuestaria()
                || !preferencias.keySet().equals(new HashSet<>(censo))
                || !utilidades.keySet().equals(new HashSet<>(censo))) {

            failed("Datos de evaluacion invalidos");
            return;
        }

        preferenciasVerdaderas.clear();
        utilidadesVerdaderas.clear();

        for (String votante : censo) {

            preferenciasVerdaderas.put(
                    votante, List.copyOf(preferencias.get(votante)));

            utilidadesVerdaderas.put(
                    votante, Map.copyOf(utilidades.get(votante)));
        }
    }

    // Configuracion de la modalidad presupuestaria
    @LINK
    void configurarUrnaPresupuestaria(
            String id, String reglaElegida,
            List<String> listaCenso,
            List<String> listaProyectos,
            List<String> listaDesempate,
            Map<String, List<String>> perfilInicial,
            long semilla,
            Map<String, Integer> costes,
            int presupuesto) {

        if (!"voraz".equals(reglaElegida) && !"mes".equals(reglaElegida)) {
            failed("Regla presupuestaria invalida");
            return;
        }

        if (presupuesto <= 0
                || !costes.keySet().equals(new HashSet<>(listaProyectos))
                || costes.values().stream().anyMatch(c -> c <= 0)) {

            failed("Costes o presupuesto invalidos");
            return;
        }

        configurarUrna(id, reglaElegida, listaCenso, listaProyectos,
                listaDesempate, perfilInicial, semilla);

        costesPresupuesto = new LinkedHashMap<>(costes);
        presupuestoTotal = presupuesto;
    }

    private boolean esPresupuestaria() {
        return "voraz".equals(regla) || "mes".equals(regla);
    }

    // Solo el secretario puede abrir la urna
    @OPERATION
    void abrirUrna(int plazoMs, OpFeedbackParam<String> respuesta) {
        registrarOperacion("abrirUrna", "solicitud");

        try {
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
        } finally {
            registrarOperacion("abrirUrna", "finalizacion");
        }
    }

    // Solo votantes del censo pueden depositar una unica papeleta mientras este abierta
    @OPERATION
    void depositarVoto(Object[] papeletaRaw, OpFeedbackParam<String> respuesta) {
        registrarOperacion("depositarVoto", "solicitud");

        try {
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

                case "aprobacion", "voraz", "mes" -> subconjuntoValido;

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
        } finally {
            registrarOperacion("depositarVoto", "finalizacion");
        }
    }

    // Solo el secretario puede cerrar la urna
    @OPERATION
    void cerrarUrna(OpFeedbackParam<String> estadoFinal, OpFeedbackParam<String> resultadoOut) {
        registrarOperacion("cerrarUrna", "solicitud");

        try {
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

                if (esPresupuestaria()) {
                    cerrarPresupuesto(agente, estadoFinal, resultadoOut);
                    return;
                }

                long inicioNs = System.nanoTime();
                String ganador = ReglasVotacion.calcularGanador(regla, papeletas, proyectos, desempate);
                long duracionNs = System.nanoTime() - inicioNs;

                this.estado = "CERRADA";
                this.resultadoOficial = ganador;
                getObsProperty("estado_urna").updateValue(estado);
                getObsProperty("resultado_oficial").updateValue(resultadoOficial);

                registrar(agente, "recuento_completado", "duracion_ns", String.valueOf(duracionNs));
                registrar(agente, "urna_cerrada", "ganador", ganador);
                registrarMetricasPrioridad(agente, ganador);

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
        } finally {
            registrarOperacion("cerrarUrna", "finalizacion");
        }
    }

    // Evalua el resultado oficial sobre las preferencias verdaderas
    private void registrarMetricasPrioridad(String agente, String ganador) {

        var metricas = MetricasElectorales.calcularPrioridad(
                ganador, preferenciasVerdaderas,
                utilidadesVerdaderas, proyectos);

        registrar(agente, "metricas_prioridad", "borda_normalizada",
                String.valueOf(metricas.bordaNormalizada()));

        registrar(agente, "metricas_prioridad", "bienestar",
                String.valueOf(metricas.bienestar()));

        registrar(agente, "metricas_prioridad", "bienestar_maximo",
                String.valueOf(metricas.bienestarMaximo()));

        registrar(agente, "metricas_prioridad", "distorsion",
                String.valueOf(metricas.distorsion()));

        registrar(agente, "metricas_prioridad", "condorcet",
                metricas.condorcet().name());

        // Calculamos el ganador que habria resultado con votos sinceros
        long inicioNs = System.nanoTime();

        String ganadorSincero = ReglasVotacion.calcularGanador(
                regla, perfilSincero, proyectos, desempate);

        long duracionNs = System.nanoTime() - inicioNs;

        registrar(agente, "referencia_sincera", "duracion_ns",
                String.valueOf(duracionNs));

        registrar(agente, "referencia_sincera", "ganador", ganadorSincero);

        registrar(agente, "metricas_prioridad", "cambio_ganador",
                String.valueOf(!ganadorSincero.equals(ganador)));

        // Evaluamos a los votantes configurados como estrategicos
        for (String votante : censo) {

            if ("sincera".equals(objetivos.get(votante))) {
                continue;
            }

            var estrategia = MetricasElectorales.calcularEstrategia(
                    preferenciasVerdaderas.get(votante),
                    utilidadesVerdaderas.get(votante),
                    perfilSincero.get(votante),
                    papeletas.get(votante),
                    ganadorSincero,
                    ganador,
                    "aprobacion".equalsIgnoreCase(regla));

            registrar(votante, "metricas_estrategia", "objetivo",
                    objetivos.get(votante));

            registrar(votante, "metricas_estrategia", "informacion",
                    nivelesInformacion.get(votante));

            registrar(votante, "metricas_estrategia", "cambio_papeleta",
                    String.valueOf(estrategia.cambioPapeleta()));

            registrar(votante, "metricas_estrategia", "cambio_ganador",
                    String.valueOf(estrategia.cambioGanador()));

            registrar(votante, "metricas_estrategia", "mejora_ordinal",
                    String.valueOf(estrategia.mejoraOrdinal()));

            registrar(votante, "metricas_estrategia", "variacion_utilidad",
                    String.valueOf(estrategia.variacionUtilidad()));

            registrar(votante, "metricas_estrategia", "amenaza_real",
                    String.valueOf(estrategia.amenazaReal()));

            registrar(votante, "metricas_estrategia", "bloqueo",
                    String.valueOf(estrategia.bloqueo()));

            registrar(votante, "metricas_estrategia", "cambio_innecesario",
                    String.valueOf(estrategia.cambioInnecesario()));

            registrar(votante, "metricas_estrategia", "cambio_perjudicial",
                    String.valueOf(estrategia.cambioPerjudicial()));
        }
    }

    // Recuento presupuestario una vez recibidos todos los votos
    private void cerrarPresupuesto(
            String agente,
            OpFeedbackParam<String> estadoFinal,
            OpFeedbackParam<String> resultadoOut) {

        long inicioNs = System.nanoTime();

        List<String> financiados = "voraz".equals(regla)
                ? ReglasPresupuestarias.calcularVoraz(
                        papeletas, costesPresupuesto,
                        presupuestoTotal, desempate)
                : ReglasPresupuestarias.calcularMES(
                        papeletas, costesPresupuesto,
                        presupuestoTotal, desempate);

        long duracionNs = System.nanoTime() - inicioNs;

        long inicioEJR = System.nanoTime();

        // Evaluamos EJR sobre las aprobaciones verdaderas
        var contraejemplo =
                ReglasPresupuestarias.buscarContraejemploEJR(
                        perfilSincero, costesPresupuesto,
                        presupuestoTotal, financiados);

        long duracionEJR = System.nanoTime() - inicioEJR;

        financiadosOficiales = List.copyOf(financiados);

        gastoOficial = financiados.stream()
                .mapToInt(costesPresupuesto::get).sum();

        ejrOficial = contraejemplo.isEmpty();

        estado = "CERRADA";
        resultadoOficial = String.join(";", financiados);

        getObsProperty("estado_urna").updateValue(estado);
        getObsProperty("resultado_oficial").updateValue(resultadoOficial);

        registrar(agente, "recuento_completado", "duracion_ns",
                String.valueOf(duracionNs));

        registrar(agente, "certificacion_ejr", "duracion_ns",
                String.valueOf(duracionEJR));

        registrar(agente, "resultado_presupuestario", "presupuesto",
                String.valueOf(presupuestoTotal));

        registrar(agente, "resultado_presupuestario", "gasto",
                String.valueOf(gastoOficial));

        registrar(agente, "resultado_presupuestario", "sobrante",
                String.valueOf(presupuestoTotal - gastoOficial));

        registrar(agente, "resultado_presupuestario", "ejr",
                String.valueOf(ejrOficial));

        var metricas = MetricasElectorales.calcularPresupuesto(
                perfilSincero, costesPresupuesto,
                presupuestoTotal, financiados);

        registrar(agente, "metricas_presupuesto", "fraccion_gastada",
                String.valueOf(metricas.fraccionGastada()));

        registrar(agente, "metricas_presupuesto", "satisfaccion_media",
                String.valueOf(metricas.satisfaccionMedia()));

        registrar(agente, "metricas_presupuesto", "porcentaje_sin_cobertura",
                String.valueOf(metricas.porcentajeSinCobertura()));

        registrar(agente, "metricas_presupuesto", "exhaustiva",
                String.valueOf(metricas.exhaustiva()));

        for (String votante : censo) {

            registrar(votante, "metricas_presupuesto",
                    "satisfaccion_individual",
                    String.valueOf(metricas.satisfaccionIndividual().get(votante)));
        }

        registrar(agente, "urna_cerrada",
                "proyectos_financiados", resultadoOficial);

        estadoFinal.set("cerrada");
        resultadoOut.set(resultadoOficial);
    }

    // El secretario recupera el resultado como lista de proyectos
    @OPERATION
    void obtenerResultadoPresupuestario(
            OpFeedbackParam<Object[]> financiadosOut,
            OpFeedbackParam<Integer> gastoOut,
            OpFeedbackParam<String> ejrOut) {
        registrarOperacion("obtenerResultadoPresupuestario", "solicitud");

        try {

            if (!"secretario".equals(getCurrentOpAgentId().getAgentName())
                    || !esPresupuestaria() || !"CERRADA".equals(estado)) {

                failed("Resultado presupuestario no disponible");
                return;
            }

            financiadosOut.set(financiadosOficiales.toArray(new Object[0]));
            gastoOut.set(gastoOficial);
            ejrOut.set(String.valueOf(ejrOficial));
        } finally {
            registrarOperacion("obtenerResultadoPresupuestario", "finalizacion");
        }
    }

    // Solo el secretario puede configurar las estrategias antes de abrir la urna
    @OPERATION
    void configurarEstrategia(
            String votante,
            String objetivo,
            String informacion,
            OpFeedbackParam<String> respuesta) {
        registrarOperacion("configurarEstrategia", "solicitud");

        try {

            String agente = getCurrentOpAgentId().getAgentName();

            if (!"secretario".equals(agente)
                    || !"CONFIGURADA".equals(estado)
                    || !censo.contains(votante)) {

                respuesta.set("rechazado:no_autorizado");
                return;
            }

            boolean configuracionValida =
                    ("sincera".equals(objetivo) && "ninguna".equals(informacion))
                    || (( "mejora".equals(objetivo) || "defensiva".equals(objetivo))
                    && ("completa".equals(informacion) || "parcial".equals(informacion)));

            // La dictadura se utiliza como referencia sincera
            if ("dictadura".equalsIgnoreCase(regla)
                    && !"sincera".equals(objetivo)) {

                respuesta.set("rechazado:dictadura_sincera");
                return;
            }

            // En presupuesto solo se permite la estrategia sincera
            if (esPresupuestaria() && !"sincera".equals(objetivo)) {

                respuesta.set("rechazado:presupuesto_sincero");
                return;
            }

            if (!configuracionValida) {
                respuesta.set("rechazado:estrategia_invalida");
                return;
            }

            objetivos.put(votante, objetivo);
            nivelesInformacion.put(votante, informacion);

            registrar(votante, "estrategia_configurada",
                    "estrategia", objetivo + "/" + informacion);

            respuesta.set("ok");
        } finally {
            registrarOperacion("configurarEstrategia", "finalizacion");
        }
    }

    // Cada votante consulta su propia configuracion estrategica
    @OPERATION
    void obtenerMiEstrategia(
            OpFeedbackParam<String> objetivoOut,
            OpFeedbackParam<String> informacionOut) {
        registrarOperacion("obtenerMiEstrategia", "solicitud");

        try {

            String agente = getCurrentOpAgentId().getAgentName();

            if (!censo.contains(agente) || !"ABIERTA".equals(estado)) {
                failed("Consulta de estrategia no autorizada");
                return;
            }

            objetivoOut.set(objetivos.get(agente));
            informacionOut.set(nivelesInformacion.get(agente));
        } finally {
            registrarOperacion("obtenerMiEstrategia", "finalizacion");
        }
    }

    // Devuelve exclusivamente la informacion autorizada para el votante
    @OPERATION
    void consultarInformacion(
            OpFeedbackParam<Object[]> perfilOut,
            OpFeedbackParam<Integer> totalOtrosOut) {
        registrarOperacion("consultarInformacion", "solicitud");

        try {

            String agente = getCurrentOpAgentId().getAgentName();

            if (!censo.contains(agente)
                    || !"ABIERTA".equals(estado)
                    || System.currentTimeMillis() > horaLimiteMs) {

                registrar(agente, "consulta_rechazada", "motivo", "no_autorizado");
                failed("Consulta no autorizada");
                return;
            }

            String nivel = nivelesInformacion.get(agente);

            if ("ninguna".equals(nivel)) {
                registrar(agente, "consulta_rechazada", "motivo", "sin_permiso");
                failed("El votante no tiene permiso para consultar informacion");
                return;
            }

            List<String> otros = new ArrayList<>(censo);
            otros.remove(agente);

            List<List<String>> informacion;

            if ("completa".equals(nivel)) {

                // Devuelve todas las papeletas sinceras excepto la propia
                informacion = new ArrayList<>();

                for (String votante : otros) {
                    informacion.add(new ArrayList<>(perfilSincero.get(votante)));
                }

            } else {

                // Generamos un unico sondeo por votante y eleccion
                if (!sondeos.containsKey(agente)) {

                    int k = (int) Math.ceil(0.40 * otros.size());

                    // Utilizamos un flujo aleatorio independiente
                    long semillaSondeo = semillaEleccion
                            ^ 0x517CC1B727220A95L
                            ^ (0x9E3779B97F4A7C15L * (censo.indexOf(agente) + 1L));

                    Collections.shuffle(otros, new Random(semillaSondeo));

                    List<List<String>> muestra = new ArrayList<>();

                    // Muestreo sin reemplazo y sin identificar a los participantes
                    for (int i = 0; i < k; i++) {
                        muestra.add(new ArrayList<>(
                                perfilSincero.get(otros.get(i))));
                    }

                    sondeos.put(agente, muestra);
                }

                // Los reintentos devuelven exactamente la misma muestra
                informacion = sondeos.get(agente);
            }

            Object[] resultado = informacion.stream()
                    .map(lista -> lista.toArray(new Object[0]))
                    .toArray();

            perfilOut.set(resultado);
            totalOtrosOut.set(otros.size());

            registrar(agente, "consulta_" + nivel,
                    "papeletas_recibidas", String.valueOf(informacion.size()));

            int bytes = Arrays.deepToString(resultado)
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8).length;

            registrar(agente, "consulta_" + nivel,
                    "bytes_contenido_utf8", String.valueOf(bytes));
        } finally {
            registrarOperacion("consultarInformacion", "finalizacion");
        }
    }

    // Devuelve semillas independientes para la estimacion y las candidatas
    @OPERATION
    void obtenerSemillasBusqueda(
            OpFeedbackParam<String> imputacionOut,
            OpFeedbackParam<String> candidatasOut) {
        registrarOperacion("obtenerSemillasBusqueda", "solicitud");

        try {

            String agente = getCurrentOpAgentId().getAgentName();

            if (!censo.contains(agente)
                    || !"ABIERTA".equals(estado)
                    || "ninguna".equals(nivelesInformacion.get(agente))) {

                failed("Consulta de semillas no autorizada");
                return;
            }

            long base = semillaEleccion
                    ^ (0x9E3779B97F4A7C15L * (censo.indexOf(agente) + 1L));

            long semillaImputacion =
                    new Random(base ^ 0xD1B54A32D192ED03L).nextLong();

            long semillaCandidatas =
                    new Random(base ^ 0x94D049BB133111EBL).nextLong();

            imputacionOut.set(String.valueOf(semillaImputacion));
            candidatasOut.set(String.valueOf(semillaCandidatas));
        } finally {
            registrarOperacion("obtenerSemillasBusqueda", "finalizacion");
        }
    }

    // Registra las operaciones entre agentes y la urna
    private void registrarOperacion(String operacion, String fase) {

        String agente = getCurrentOpAgentId().getAgentName();

        registrar(agente, "operacion_" + fase,
                "urna." + operacion, "1");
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