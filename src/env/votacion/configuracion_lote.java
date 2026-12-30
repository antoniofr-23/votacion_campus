package votacion;

import jason.asSemantics.DefaultInternalAction;
import jason.asSemantics.TransitionSystem;
import jason.asSemantics.Unifier;
import jason.asSyntax.*;
import java.nio.file.Path;
import java.util.List;

public class configuracion_lote extends DefaultInternalAction {

    @Override
    public Object execute(
            TransitionSystem ts,
            Unifier un,
            Term[] args) throws Exception {

        String escenario = System.getProperty("votacion.escenario", "base");

        String modo = "individual";
        int n = 5;
        int plazo = 10000;
        List<LoteExperimental.Tarea> tareas = List.of();

        if ("experimental_lote_prueba".equals(escenario)
                || "experimental_lote".equals(escenario)) {

            modo = "lote";

            plazo = Integer.parseInt(
                    System.getProperty("votacion.plazo", "60000"));

            if (plazo <= 0) {
                throw new IllegalArgumentException("Plazo invalido");
            }

            if ("experimental_lote_prueba".equals(escenario)) {

                tareas = LoteExperimental.prueba();

            } else {

                n = Integer.parseInt(
                        System.getProperty("votacion.n", "5"));

                int limite = Integer.parseInt(
                        System.getProperty("votacion.limite", "0"));

                String reanudar = System.getProperty("votacion.reanudar", "true");

                if (!List.of("true", "false").contains(reanudar)) {
                    throw new IllegalArgumentException("Valor de reanudar invalido");
                }

                tareas = LoteExperimental.seleccionar(
                        LoteExperimental.generar(n),
                        Path.of("resultados"),
                        Boolean.parseBoolean(reanudar),
                        limite);
            }

            System.out.println("[Lote] Votantes: " + n
                    + "; elecciones seleccionadas: " + tareas.size());
        }

        ListTerm lista = ASSyntax.createList();

        for (LoteExperimental.Tarea tarea : tareas) {

            lista.add(ASSyntax.createStructure("tarea",
                    ASSyntax.createString(tarea.id()),
                    ASSyntax.createString(tarea.perfilId()),
                    ASSyntax.createString(tarea.regla()),
                    ASSyntax.createNumber(tarea.m()),
                    ASSyntax.createString(tarea.esperado())));
        }

        return un.unifies(args[0], ASSyntax.createString(modo))
                && un.unifies(args[1], lista)
                && un.unifies(args[2], ASSyntax.createNumber(plazo))
                && un.unifies(args[3], ASSyntax.createNumber(n));
    }
}
