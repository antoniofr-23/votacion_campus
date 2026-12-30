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
            Id, Regla, NumeroProyectos, Objetivo, Nivel,
            Esperado, PerfilId, PlazoMs);

        Semilla = 42;

        // 3. Pedir al generador que prepare el escenario
        if (Regla == "voraz" | Regla == "mes") {

            prepararEleccionPresupuestaria(
                Id, Semilla, Regla, Censo, Proyectos,
                Desempate, Costes, Presupuesto);

            +modalidad_presupuestaria(Id);
            +condiciones_presupuesto_actual(Id, Costes, Presupuesto);
            +datos_publicos(Id, Censo, Proyectos, Desempate);

            if (Regla == "voraz") {
                +presupuesto_esperado(Id, 55, "false");
            } else {
                +presupuesto_esperado(Id, 35, "true");
            };

        } else {

            if (PerfilId == "") {

                prepararEleccionConProyectos(
                    Id, Semilla, Regla,
                    NumeroProyectos, Censo, Proyectos, Desempate);

            } else {

                prepararEleccionExperimental(
                    Id, PerfilId,
                    Regla, Censo, Proyectos, Desempate);

            };

            +datos_publicos(Id, Censo, Proyectos, Desempate);
        };

        ?datos_publicos(Id, Censo, Proyectos, Desempate);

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

                if (modalidad_presupuestaria(Id)) {

                    ?condiciones_presupuesto_actual(Id, Costes, Presupuesto);

                    Mensaje = convocatoria(Id,
                        condiciones_presupuestarias(
                            Regla, Proyectos, Desempate, Costes, Presupuesto));

                    .send(Agente, tell, Mensaje);

                    .term2string(Mensaje, Contenido);

                    registrarMensaje("secretario", V, "tell",
                        Id, "convocatoria", Contenido);

                } else {

                    Mensaje = convocatoria(Id,
                        condiciones(Regla, Proyectos, Desempate));

                    .send(Agente, tell, Mensaje);

                    .term2string(Mensaje, Contenido);

                    registrarMensaje("secretario", V, "tell",
                        Id, "convocatoria", Contenido);
                };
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

+!comprobar_vencimiento(Id)
    : estado_local(abierta) & eleccion_actual(Id)
    <- .print("Plazo vencido. Comprobando cierre de la urna...");
       !cerrar_y_anunciar(Id).

+!comprobar_vencimiento(_)
    <- true.

// Cerrar la urna y comunicar el resultado o la incidencia a los votantes
+!cerrar_y_anunciar(Id)
    : estado_local(abierta)
      & eleccion_actual(Id)
      & censo_actual(Censo)    
    <- -+estado_local(cerrando);
       cerrarUrna(EstadoFinal, Resultado);

       if (EstadoFinal == "cerrada") {

           -+estado_local(finalizada);

           if (modalidad_presupuestaria(Id)) {

               !anunciar_presupuesto(Id, Resultado);

           } else {

               .print("=== ELECCION FINALIZADA (", Id,
                   ") -> GANADOR: ", Resultado, " ===");

               ?resultado_esperado(Id, Esperado);

                if (Esperado == "") {

                    .print("Resultado experimental registrado");

                } else {

                    if (Resultado == Esperado) {

                        .print("[PASS] Escenario ", Id, ": gana ", Resultado);

                    } else {

                        .print("[FAIL] Escenario ", Id,
                            ": esperado=", Esperado, ", obtenido=", Resultado);
                    };
                };

               for ( .member(V, Censo) ) {

                   .term2string(Agente, V);
                    MensajeResultado = resultado(Id, Resultado);

                    .send(Agente, tell, MensajeResultado);

                    .term2string(MensajeResultado, ContenidoResultado);

                    registrarMensaje("secretario", V, "tell",
                       Id, "resultado", ContenidoResultado);
                };

               !esperar_confirmaciones(Id, Censo);
            };

        } else {

            if (EstadoFinal == "incompleta") {

                -+estado_local(finalizada);

               .print("=== ELECCION INCOMPLETA (", Id,
                   ") -> MOTIVO: ", Resultado, " ===");

               for ( .member(V, Censo) ) {

                   .term2string(Agente, V);
                    MensajeIncompleta = incompleta(Id, Resultado);

                    .send(Agente, tell, MensajeIncompleta);

                    .term2string(MensajeIncompleta, ContenidoIncompleta);

                    registrarMensaje("secretario", V, "tell",
                        Id, "incompleta", ContenidoIncompleta);
               };

           } else {

               .print("Cierre rechazado por la urna: ", EstadoFinal);
               -+estado_local(abierta);
           }
       }.

// Esperar la confirmacion del resultado de todos los votantes
+!esperar_confirmaciones(Id, Censo)
    <- for ( .member(V, Censo) ) {

           .term2string(Agente, V);

           .wait(resultado_confirmado(Id)[source(Agente)], 60000);
       };

       .print("Todos los votantes han confirmado el resultado de ", Id);

       +eleccion_completada(Id).

+!cerrar_y_anunciar(_)
    <- true.

// Anunciar la seleccion presupuestaria y comprobar el caso B7
+!anunciar_presupuesto(Id, Resultado)
    : censo_actual(Censo)
      & resultado_esperado(Id, Esperado)
      & presupuesto_esperado(Id, GastoEsperado, EJREsperado)

    <- obtenerResultadoPresupuestario(Financiados, Gasto, EJR);

       .print("=== PRESUPUESTO FINALIZADO (", Id, ") ===");
       .print("Proyectos financiados: ", Financiados);
       .print("Gasto: ", Gasto);
       .print("Cumple EJR: ", EJR);

       if (Resultado == Esperado
           & Gasto == GastoEsperado
           & EJR == EJREsperado) {

           .print("[PASS] B7: ", Id, ", gasto=", Gasto, ", EJR=", EJR);

       } else {

           .print("[FAIL] B7: ", Id);
       };

       for (.member(V, Censo)) {

           .term2string(Agente, V);

            MensajePresupuesto =
                resultado_presupuestario(Id, Financiados, Gasto, EJR);

            .send(Agente, tell, MensajePresupuesto);

            .term2string(MensajePresupuesto, ContenidoPresupuesto);

            registrarMensaje("secretario", V, "tell",
                Id, "resultado_presupuestario", ContenidoPresupuesto);
       }.

{ include("$jacamo/templates/common-cartago.asl") }
{ include("$jacamo/templates/common-moise.asl") }