+!votar_normal
    <- obtenerMiPreferencia(Pref);
       depositarVoto(Pref, Resp);
       .print("Voto normal -> ", Resp).

+!probar_cerrar
    <- cerrarUrna(Estado, _);
       if (Estado == "rechazado:no_autorizado") {
           .print("[PASS] B6b: Votante no puede cerrar la urna (", Estado, ")");
       } else {
           .print("[FAIL] B6b: Respuesta inesperada: ", Estado);
       }.

+!probar_duplicado
    <- obtenerMiPreferencia(Pref);
       depositarVoto(Pref, Resp);
       if (Resp == "rechazado:voto_duplicado") {
           .print("[PASS] B5b: Voto duplicado rechazado (", Resp, ")");
       } else {
           .print("[FAIL] B5b: Respuesta inesperada: ", Resp);
       }.

+!probar_tardio
    <- obtenerMiPreferencia(Pref);
       depositarVoto(Pref, Resp);
       if (Resp == "rechazado:urna_no_abierta") {
           .print("[PASS] B5d: Voto tardio rechazado (", Resp, ")");
       } else {
           .print("[FAIL] B5d: Respuesta inesperada: ", Resp);
       }.

{ include("$jacamo/templates/common-cartago.asl") }
{ include("$jacamo/templates/common-moise.asl") }