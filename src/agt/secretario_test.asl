!ejecutar_pruebas.

+!ejecutar_pruebas
    <- .wait(600);
       lookupArtifact("generador", GenId);
       lookupArtifact("urna", UrnaId);
       lookupArtifact("recolector", RecId);
       linkArtifacts(GenId, "out-urna", UrnaId);
       linkArtifacts(GenId, "out-recolector", RecId);
       linkArtifacts(UrnaId, "out-recolector", RecId);

       .print("========== INICIO PRUEBAS B1, B5, B6, B9 ==========");

       // Preparar y abrir eleccion para B5 y B6
       prepararEleccion("test_b5_b6", 42, "pluralidad", _, _, _);
       abrirUrna(10000, _);

       // B6a: El secretario intenta votar
       depositarVoto(["biblioteca","bicicletas","deporte"], RSec);
       if (RSec == "rechazado:no_autorizado") {
           .print("[PASS] B6a: Secretario no puede votar (", RSec, ")");
       } else {
           .print("[FAIL] B6a: Respuesta inesperada: ", RSec);
       };

       // B6b: Un votante intenta cerrar la urna
       .send(votante1, achieve, probar_cerrar);
       .wait(300);

       // B5a: Votan solo 4 votantes y el secretario intenta cierre prematuro
       .send([votante1, votante2, votante3, votante4], achieve, votar_normal);
       .wait(500);
       cerrarUrna(EPrem, _);
       if (EPrem == "rechazado:faltan_votos") {
           .print("[PASS] B5a: Cierre prematuro con 4 votos rechazado (", EPrem, ")");
       } else {
           .print("[FAIL] B5a: Respuesta inesperada: ", EPrem);
       };

       // B5b: votante1 intenta votar duplicado
       .send(votante1, achieve, probar_duplicado);
       .wait(300);

       // B1 + B5c: vota votante5 y cerramos normalmente
       .send(votante5, achieve, votar_normal);
       .wait(400);
       cerrarUrna(EFin, Gan);
       if (EFin == "cerrada" & Gan == "biblioteca") {
           .print("[PASS] B1/B5c: Cierre correcto con 5 votos, gana ", Gan);
       } else {
           .print("[FAIL] B1/B5c: Estado=", EFin, " Ganador=", Gan);
       };

       // B5d: votante5 intenta voto tardio con urna cerrada
       .send(votante5, achieve, probar_tardio);
       .wait(300);

       // B9: Nueva eleccion con plazo corto (1500 ms) y solo 4 votos
       prepararEleccion("test_b9", 42, "pluralidad", _, _, _);
       abrirUrna(1500, _);
       .send([votante1, votante2, votante3, votante4], achieve, votar_normal);
       .wait(1700);
       cerrarUrna(EB9, MotivoB9);
       if (EB9 == "incompleta") {
           .print("[PASS] B9: Plazo vencido con 4 votos -> ", EB9, " (", MotivoB9, ")");
       } else {
           .print("[FAIL] B9: Estado=", EB9, " Motivo=", MotivoB9);
       };

       .print("========== FIN PRUEBAS ==========").

{ include("$jacamo/templates/common-cartago.asl") }
{ include("$jacamo/templates/common-moise.asl") }