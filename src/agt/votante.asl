// 1. Recibir convocatoria del secretario (ignorando duplicados del mismo Id)
+convocatoria(Id, condiciones(Regla, Proyectos, Desempate))[source(secretario)]
    : not participando(Id)
    <- +participando(Id);
       .my_name(Yo);
       .term2string(Yo, YoStr);

        // Confirmar recepcion al secretario
        MensajeAcuse = recepcion_confirmada(Id);

        .send(secretario, tell, MensajeAcuse);

        .term2string(MensajeAcuse, ContenidoAcuse);

        registrarMensaje(YoStr, "secretario", "tell",
            Id, "recepcion_confirmada", ContenidoAcuse);

       // Recuperar preferencia verdadera del generador (separada de la papeleta)
       obtenerMiPreferencia(PrefVerdadera);
       +preferencia_verdadera(Id, PrefVerdadera);

       // Recuperar la papeleta sincera correspondiente a la regla
       obtenerMiPapeletaSincera(PapeletaSincera);
       +papeleta_sincera(Id, PapeletaSincera);

       // Recuperar el objetivo y el nivel de informacion asignados
        obtenerMiEstrategia(Objetivo, Nivel);
        +estrategia(Id, Objetivo, Nivel);

       // Decidir que papeleta emitir
       !decidir_papeleta(Id, Regla, Proyectos, Desempate).

// En presupuesto solo se emiten aprobaciones sinceras
+convocatoria(Id, condiciones_presupuestarias(
        Regla, Proyectos, Desempate, Costes, Presupuesto))[source(secretario)]
    : not participando(Id)

    <- +participando(Id);

       +condiciones_presupuesto(
           Id, Regla, Proyectos, Desempate, Costes, Presupuesto);

       .my_name(Yo);
       .term2string(Yo, YoStr);

        MensajeAcuse = recepcion_confirmada(Id);

        .send(secretario, tell, MensajeAcuse);

        .term2string(MensajeAcuse, ContenidoAcuse);

        registrarMensaje(YoStr, "secretario", "tell",
            Id, "recepcion_confirmada", ContenidoAcuse);

       obtenerMiPapeletaSincera(Papeleta);
       +papeleta_decidida(Id, Papeleta);

       !emitir_voto(Id).

// Ignorar convocatorias duplicadas
+convocatoria(Id, _)[source(secretario)] : participando(Id)
    <- true.

// 2. Decidir papeleta (estrategia sincera segun la regla electoral)
+!decidir_papeleta(Id, _Regla, _Proyectos, _Desempate)
    : estrategia(Id, "sincera", "ninguna")
      & papeleta_sincera(Id, PapeletaSincera)
    <- +papeleta_decidida(Id, PapeletaSincera);
       !emitir_voto(Id).

// Estrategias de mejora y defensiva
+!decidir_papeleta(Id, Regla, Proyectos, Desempate)
    : estrategia(Id, Objetivo, Nivel)
      & not estrategia(Id, "sincera", "ninguna")
      & preferencia_verdadera(Id, PrefVerdadera)
      & papeleta_sincera(Id, PapeletaSincera)
    <- consultarInformacion(Observadas, TotalOtros);
       obtenerSemillasBusqueda(SemillaImputacion, SemillaCandidatas);

       // Preparamos el perfil estimado y las papeletas candidatas
       votacion.preparar_busqueda(
           Regla, Proyectos, Desempate, PapeletaSincera,
           Observadas, TotalOtros, SemillaImputacion,
           SemillaCandidatas, 1000, PerfilEstimado, Candidatas);

       // La primera candidata siempre es la papeleta sincera
       Candidatas = [Primera|Resto];

       // Evaluamos primero el resultado del voto sincero
       votacion.evaluar_candidata(
           Regla, PerfilEstimado, Primera, Proyectos,
           Desempate, Objetivo, PrefVerdadera,
           Ganador, Valor, Tiempo);

       +contexto_busqueda(
           Id, Regla, PerfilEstimado, Proyectos,
           Desempate, Objetivo, PrefVerdadera);

       .print("Estrategia: ", Objetivo, " / ", Nivel);
       .print("Ganador sincero previsto: ", Ganador);

       +ganador_sincero_previsto(Id, Ganador);
       +primera_mejora_ns(Id, -1);

       // Lanzamos la busqueda mediante eventos independientes
       !!buscar_candidatas(
           Id, Resto, Primera, Valor, Ganador, 1, Tiempo).


// Evaluar una candidata y conservar la mejor encontrada
+!buscar_candidatas(
        Id, [Candidata|Resto], Mejor,
        MejorValor, MejorGanador, N, TiempoTotal)
    : participando(Id)
      & contexto_busqueda(
          Id, Regla, PerfilEstimado, Proyectos,
          Desempate, Objetivo, PrefVerdadera)
    <- votacion.evaluar_candidata(
           Regla, PerfilEstimado, Candidata, Proyectos,
           Desempate, Objetivo, PrefVerdadera,
           Ganador, Valor, Tiempo);

       NuevoN = N + 1;
       NuevoTiempo = TiempoTotal + Tiempo;

       // Solo sustituimos la papeleta si el resultado mejora
       if (Valor > MejorValor) {

        // Registramos el tiempo acumulado hasta la primera mejora
        if (primera_mejora_ns(Id, -1)) {
            -primera_mejora_ns(Id, -1);
            +primera_mejora_ns(Id, NuevoTiempo);
        };

           !!buscar_candidatas(
               Id, Resto, Candidata, Valor,
               Ganador, NuevoN, NuevoTiempo);

       } else {

           !!buscar_candidatas(
               Id, Resto, Mejor, MejorValor,
               MejorGanador, NuevoN, NuevoTiempo);
       }.


// Finalizar la busqueda y emitir la papeleta elegida
+!buscar_candidatas(Id, [], Mejor, _Valor, Ganador, N, Tiempo)
    : participando(Id)
      & ganador_sincero_previsto(Id, GanadorSincero)
      & primera_mejora_ns(Id, PrimeraMejora)
    <- +papeleta_decidida(Id, Mejor);

       .print("Candidatas evaluadas: ", N);
       .print("Tiempo de evaluacion (ns): ", Tiempo);
       .print("Ganador estrategico previsto: ", Ganador);
       .print("Papeleta estrategica elegida: ", Mejor);
       // Registramos las metricas en el CSV mediante el recolector
        registrarBusqueda(N, Tiempo, PrimeraMejora, GanadorSincero, Ganador);

       !emitir_voto(Id).


// Cancelar la busqueda si la eleccion ha finalizado
+!buscar_candidatas(Id, _, _, _, _, _, _)
    : not participando(Id)
    <- true.

// 3. Depositar voto en la urna y gestionar su respuesta
+!emitir_voto(Id) : papeleta_decidida(Id, Papeleta)
    <- depositarVoto(Papeleta, Respuesta);
       if (Respuesta == "aceptado") {
           +voto_aceptado(Id);
           .print("Voto aceptado en ", Id, " -> ", Papeleta);
       } else {
           .print("Voto rechazado en ", Id, " -> ", Respuesta);
       }.

// 4. Recibir resultado oficial y cerrar la eleccion localmente
+resultado(Id, Ganador)[source(secretario)]
    : participando(Id)
    <- .wait(voto_aceptado(Id), 60000);

       +resultado_recibido(Id, Ganador);
       -participando(Id);

       .print("Resultado recibido (", Id, "): gana ", Ganador);

       !limpiar_eleccion(Id);

       .my_name(Yo);
       .term2string(Yo, YoStr);

       MensajeConfirmacion = resultado_confirmado(Id);

       .term2string(MensajeConfirmacion, ContenidoConfirmacion);

       registrarMensaje(YoStr, "secretario", "tell",
           Id, "resultado_confirmado", ContenidoConfirmacion);

       .send(secretario, tell, MensajeConfirmacion).

// Eliminar las creencias locales antes de confirmar la finalizacion
+!limpiar_eleccion(Id)
    <- .abolish(convocatoria(Id, _));
       .abolish(preferencia_verdadera(Id, _));
       .abolish(papeleta_sincera(Id, _));
       .abolish(estrategia(Id, _, _));
       .abolish(contexto_busqueda(Id, _, _, _, _, _, _));
       .abolish(ganador_sincero_previsto(Id, _));
       .abolish(primera_mejora_ns(Id, _));
       .abolish(papeleta_decidida(Id, _));
       .abolish(voto_aceptado(Id));
       .abolish(resultado(Id, _));
       .abolish(resultado_recibido(Id, _)).

// Recibir los proyectos financiados en la modalidad presupuestaria
+resultado_presupuestario(Id, Financiados, Gasto, EJR)[source(secretario)]
    <- +resultado_presupuesto_recibido(Id, Financiados, Gasto, EJR);

       -participando(Id);

       .print("Resultado presupuestario (", Id, "): ", Financiados).

// 5. Recibir aviso de eleccion incompleta
+incompleta(Id, Motivo)[source(secretario)]
    <- +eleccion_incompleta(Id, Motivo);
       -participando(Id);
       .print("Eleccion incompleta (", Id, "). Motivo: ", Motivo).

{ include("$jacamo/templates/common-cartago.asl") }
{ include("$jacamo/templates/common-moise.asl") }
