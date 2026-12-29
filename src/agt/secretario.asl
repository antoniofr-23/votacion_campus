// Objetivo inicial del secretario
!iniciar_eleccion.

+!iniciar_eleccion
    <- .wait(500);
       .print("Iniciando eleccion...");

       // 1. Enlazar los artefactos del workspace
       lookupArtifact("generador", GenId);
       lookupArtifact("urna", UrnaId);
       lookupArtifact("recolector", RecId);
       linkArtifacts(GenId, "out-urna", UrnaId);
       linkArtifacts(GenId, "out-recolector", RecId);
       linkArtifacts(UrnaId, "out-recolector", RecId);

        // 2. Recuperar la configuracion del escenario seleccionado
        votacion.configuracion_escenario(
            Id, Regla, NumeroProyectos, Objetivo, Nivel, Esperado);

        Semilla = 42;
        PlazoMs = 10000;

       // 3. Pedir al generador que prepare el escenario
        prepararEleccionConProyectos(
            Id, Semilla, Regla,
            NumeroProyectos, Censo, Proyectos, Desempate);

        +eleccion_actual(Id);
        +censo_actual(Censo);
        +resultado_esperado(Id, Esperado);

        // Configuramos el quinto votante segun el escenario
        if (Objetivo == "sincera") {

            .print("Todos los votantes utilizan la estrategia sincera");

        } else {

            configurarEstrategia("votante5", Objetivo, Nivel, RespEstrategia);
            .print("Configuracion estrategica: ", RespEstrategia);

            if (RespEstrategia == "ok") {
                .print("Estrategia configurada correctamente");
            } else {
                .fail;
            };
        };

       // 4. Abrir la urna
       abrirUrna(PlazoMs, RespAbrir);
       if (RespAbrir == "ok") {
           -+estado_local(abierta);
           .print("Urna abierta. Enviando convocatoria a los votantes...");

           // 5. Enviar convocatoria a cada votante del censo
           for ( .member(V, Censo) ) {
               .term2string(Agente, V);
               .send(Agente, tell, convocatoria(Id, condiciones(Regla, Proyectos, Desempate)));
               registrarMensaje("secretario", V, "tell", Id, "convocatoria");
           };

           // 6. Lanzar en paralelo el control de plazo vencido
           !!vigilar_plazo(Id, PlazoMs);
       } else {
           .print("Error al abrir la urna: ", RespAbrir);
       }.

// Recibir acuse de recepcion sin duplicar
+recepcion_confirmada(Id)[source(V)] : not acuse_recibido(Id, V)
    <- +acuse_recibido(Id, V);
       .print("Acuse recibido de ", V, " para ", Id).

// Ignorar acuses repetidos
+recepcion_confirmada(Id)[source(V)] : acuse_recibido(Id, V)
    <- true.

// Observar el contador de votos de la urna; al llegar al total, cerrar
+votos_recibidos(N)
    : total_votantes(T) & T > 0 & N == T & estado_local(abierta) & eleccion_actual(Id)
    <- .print("Todos los votos recibidos (", N, "/", T, "). Solicitando cierre...");
       !cerrar_y_anunciar(Id).

// Control del plazo maximo
+!vigilar_plazo(Id, PlazoMs)
    <- .wait(PlazoMs);
       !comprobar_vencimiento(Id).

+!comprobar_vencimiento(Id) : estado_local(abierta)
    <- .print("Plazo vencido. Comprobando cierre de la urna...");
       !cerrar_y_anunciar(Id).

+!comprobar_vencimiento(_)
    <- true.

// Cerrar la urna y comunicar el resultado o la incidencia a los votantes
+!cerrar_y_anunciar(Id) : estado_local(abierta) & censo_actual(Censo)
    <- -+estado_local(cerrando);
       cerrarUrna(EstadoFinal, Resultado);

       if (EstadoFinal == "cerrada") {
           -+estado_local(finalizada);
           .print("=== ELECCION FINALIZADA (", Id, ") -> GANADOR: ", Resultado, " ===");
           // Comprobamos el ganador obtenido con el esperado para esta prueba
            ?resultado_esperado(Id, Esperado);

            if (Resultado == Esperado) {

                .print("[PASS] Escenario ", Id, ": gana ", Resultado);

            } else {

                .print("[FAIL] Escenario ", Id,
                    ": esperado=", Esperado, ", obtenido=", Resultado);
            };
           for ( .member(V, Censo) ) {
               .term2string(Agente, V);
               .send(Agente, tell, resultado(Id, Resultado));
               registrarMensaje("secretario", V, "tell", Id, "resultado");
           };
       } else {
           if (EstadoFinal == "incompleta") {
               -+estado_local(finalizada);
               .print("=== ELECCION INCOMPLETA (", Id, ") -> MOTIVO: ", Resultado, " ===");
               for ( .member(V, Censo) ) {
                   .term2string(Agente, V);
                   .send(Agente, tell, incompleta(Id, Resultado));
                   registrarMensaje("secretario", V, "tell", Id, "incompleta");
               };
           } else {
               .print("Cierre rechazado por la urna: ", EstadoFinal);
               -+estado_local(abierta);
           }
       }.

+!cerrar_y_anunciar(_)
    <- true.

{ include("$jacamo/templates/common-cartago.asl") }
{ include("$jacamo/templates/common-moise.asl") }