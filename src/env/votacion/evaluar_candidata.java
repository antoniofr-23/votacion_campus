package votacion;

import jason.asSemantics.DefaultInternalAction;
import jason.asSemantics.TransitionSystem;
import jason.asSemantics.Unifier;
import jason.asSyntax.*;

import java.util.*;

public class evaluar_candidata extends DefaultInternalAction {

    @Override
    public Object execute(
            TransitionSystem ts,
            Unifier un,
            Term[] args) throws Exception {

        String regla = preparar_busqueda.texto(args[0]);

        List<List<String>> perfil =
                preparar_busqueda.convertirPerfil(args[1]);

        List<String> candidata =
                preparar_busqueda.convertirLista(args[2]);

        List<String> proyectos =
                preparar_busqueda.convertirLista(args[3]);

        List<String> desempate =
                preparar_busqueda.convertirLista(args[4]);

        String objetivo = preparar_busqueda.texto(args[5]);

        List<String> preferenciaVerdadera =
                preparar_busqueda.convertirLista(args[6]);

        long inicio = System.nanoTime();

        // Calculamos el ganador hipotetico de la candidata
        String ganador = EstrategiasVotacion.evaluarPapeleta(
                regla, perfil, candidata, proyectos, desempate);

        // Valoramos el resultado segun el objetivo del agente
        int valor = EstrategiasVotacion.valorObjetivo(
                objetivo, ganador, preferenciaVerdadera);

        long duracion = System.nanoTime() - inicio;

        return un.unifies(args[7], ASSyntax.createString(ganador))
                && un.unifies(args[8], ASSyntax.createNumber(valor))
                && un.unifies(args[9], ASSyntax.createNumber(duracion));
    }
}