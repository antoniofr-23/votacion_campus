// Estrategia por defecto (Roi anadira aqui las estrategias de mejora y defensiva)
estrategia(sincera).

// 1. Recibir convocatoria del secretario (ignorando duplicados del mismo Id)
+convocatoria(Id, condiciones(Regla, Proyectos, Desempate))[source(secretario)]
    : not participando(Id)
    <- +participando(Id);
       .my_name(Yo);
       .term2string(Yo, YoStr);

       // Confirmar recepcion al secretario
       .send(secretario, tell, recepcion_confirmada(Id));
       registrarMensaje(YoStr, "secretario", "tell", Id, "recepcion_confirmada");

       // Recuperar preferencia verdadera del generador (separada de la papeleta)
       obtenerMiPreferencia(PrefVerdadera);
       +preferencia_verdadera(Id, PrefVerdadera);

       // Recuperar la papeleta sincera correspondiente a la regla
       obtenerMiPapeletaSincera(PapeletaSincera);
       +papeleta_sincera(Id, PapeletaSincera);

       // Decidir que papeleta emitir
       !decidir_papeleta(Id, Regla, Proyectos, Desempate).

// Ignorar convocatorias duplicadas
+convocatoria(Id, _)[source(secretario)] : participando(Id)
    <- true.

// 2. Decidir papeleta (estrategia sincera segun la regla electoral)
+!decidir_papeleta(Id, _Regla, _Proyectos, _Desempate)
    : estrategia(sincera) & papeleta_sincera(Id, PapeletaSincera)
    <- +papeleta_decidida(Id, PapeletaSincera);
       !emitir_voto(Id).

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
    <- +resultado_recibido(Id, Ganador);
       -participando(Id);
       .print("Resultado recibido (", Id, "): gana ", Ganador).

// 5. Recibir aviso de eleccion incompleta
+incompleta(Id, Motivo)[source(secretario)]
    <- +eleccion_incompleta(Id, Motivo);
       -participando(Id);
       .print("Eleccion incompleta (", Id, "). Motivo: ", Motivo).

{ include("$jacamo/templates/common-cartago.asl") }
{ include("$jacamo/templates/common-moise.asl") }