package votacion;

import jason.asSemantics.DefaultInternalAction;
import jason.asSemantics.TransitionSystem;
import jason.asSemantics.Unifier;
import jason.asSyntax.*;

public class configuracion_escenario extends DefaultInternalAction {

    // Parametros de los escenarios de validacion
    private record Escenario(
            String id,
            String regla,
            int proyectos,
            String objetivo,
            String informacion,
            String esperado) {}

    @Override
    public Object execute(
            TransitionSystem ts,
            Unifier un,
            Term[] args) throws Exception {

        String nombre = System.getProperty(
                "votacion.escenario", "base");

        // Seleccionamos un escenario reproducible de prueba
        Escenario escenario = switch (nombre) {

            case "base" ->
                    new Escenario("eleccion_1", "pluralidad", 3,
                            "sincera", "ninguna", "biblioteca");

            case "aprobacion" ->
                    new Escenario("prueba_aprobacion", "aprobacion", 3,
                            "sincera", "ninguna", "bicicletas");

            case "borda", "copeland", "irv", "kemeny" ->
                    new Escenario("prueba_" + nombre, nombre, 3,
                            "sincera", "ninguna", "bicicletas");

            case "dictadura" ->
                    new Escenario("prueba_dictadura", "dictadura", 3,
                            "sincera", "ninguna", "biblioteca");

            case "mejora_completa" ->
                    new Escenario("prueba_mejora_completa", "pluralidad", 3,
                            "mejora", "completa", "bicicletas");

            case "defensiva_completa" ->
                    new Escenario("prueba_defensiva_completa", "pluralidad", 3,
                            "defensiva", "completa", "bicicletas");

            case "mejora_parcial" ->
                    new Escenario("prueba_mejora_parcial", "pluralidad", 3,
                            "mejora", "parcial", "biblioteca");

            case "defensiva_parcial" ->
                    new Escenario("prueba_defensiva_parcial", "pluralidad", 3,
                            "defensiva", "parcial", "biblioteca");

            case "mejora_4" ->
                    new Escenario("prueba_mejora_4", "pluralidad", 4,
                            "mejora", "completa", "bicicletas");

            case "defensiva_4" ->
                    new Escenario("prueba_defensiva_4", "pluralidad", 4,
                            "defensiva", "completa", "biblioteca");

            // Escenarios para validar la búsqueda estratégica con las demás reglas
            case "mejora_borda" ->
                    new Escenario("prueba_mejora_borda", "borda", 3,
                            "mejora", "completa", "bicicletas");

            case "mejora_copeland" ->
                    new Escenario("prueba_mejora_copeland", "copeland", 3,
                            "mejora", "completa", "bicicletas");

            case "mejora_kemeny" ->
                    new Escenario("prueba_mejora_kemeny", "kemeny", 3,
                            "mejora", "completa", "bicicletas");

            case "mejora_irv" ->
                    new Escenario("prueba_mejora_irv", "irv", 3,
                            "mejora", "completa", "bicicletas");

            case "mejora_aprobacion" ->
                    new Escenario("prueba_mejora_aprobacion", "aprobacion", 3,
                            "mejora", "completa", "bicicletas");

            // Escenarios presupuestarios de la tabla 5
            case "presupuesto_voraz" ->
                    new Escenario("prueba_presupuesto_voraz", "voraz", 3,
                            "sincera", "ninguna", "biblioteca;sala_estudio");

            case "presupuesto_mes" ->
                    new Escenario("prueba_presupuesto_mes", "mes", 3,
                            "sincera", "ninguna", "sala_estudio;bicicletas");

             // Escenarios de validacion con perfiles experimentales guardados
             case "experimental_pluralidad",
                   "experimental_borda",
                    "experimental_aprobacion" ->

                      new Escenario(
                              "prueba_" + nombre,
                               nombre.substring("experimental_".length()), 3,
                               "sincera",
                               "ninguna",
                                "proyecto03");   

            default -> throw new IllegalArgumentException(
                    "Escenario desconocido: " + nombre);
        };

        // Devolvemos los parametros al agente secretario
        return un.unifies(args[0], ASSyntax.createString(escenario.id()))
                && un.unifies(args[1], ASSyntax.createString(escenario.regla()))
                && un.unifies(args[2], ASSyntax.createNumber(escenario.proyectos()))
                && un.unifies(args[3], ASSyntax.createString(escenario.objetivo()))
                && un.unifies(args[4], ASSyntax.createString(escenario.informacion()))
                && un.unifies(args[5], ASSyntax.createString(escenario.esperado()));
    }
}