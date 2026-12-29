package votacion;

import jason.asSemantics.DefaultInternalAction;
import jason.asSemantics.TransitionSystem;
import jason.asSemantics.Unifier;
import jason.asSyntax.*;

import java.util.*;

public class preparar_busqueda extends DefaultInternalAction {

    @Override
    public Object execute(
            TransitionSystem ts,
            Unifier un,
            Term[] args) throws Exception {

        String regla = texto(args[0]);

        List<String> proyectos = convertirLista(args[1]);
        List<String> desempate = convertirLista(args[2]);
        List<String> sincera = convertirLista(args[3]);

        List<List<String>> observadas = convertirPerfil(args[4]);

        int totalOtros = (int) ((NumberTerm) args[5]).solve();

        long semillaImputacion = Long.parseLong(texto(args[6]));
        long semillaCandidatas = Long.parseLong(texto(args[7]));

        int limite = (int) ((NumberTerm) args[8]).solve();

        // Completamos el perfil observado una sola vez
        List<List<String>> estimacion =
                EstrategiasVotacion.estimarPerfil(
                        observadas, totalOtros, semillaImputacion);

        // Generamos las posibles papeletas del votante
        List<List<String>> candidatas =
                EstrategiasVotacion.generarCandidatas(
                        regla, proyectos, desempate,
                        sincera, semillaCandidatas, limite);

        return un.unifies(args[9], convertirAJason(estimacion))
                && un.unifies(args[10], convertirAJason(candidatas));
    }

    // Convierte un termino de Jason en texto Java
    static String texto(Term termino) {

        if (termino instanceof StringTerm cadena) {
            return cadena.getString();
        }

        return termino.toString();
    }

    // Convierte una lista de Jason en una lista de Java
    static List<String> convertirLista(Term termino) {

        List<String> resultado = new ArrayList<>();

        for (Term elemento : (ListTerm) termino) {
            resultado.add(texto(elemento));
        }

        return resultado;
    }

    // Convierte un perfil de papeletas de Jason a Java
    static List<List<String>> convertirPerfil(Term termino) {

        List<List<String>> resultado = new ArrayList<>();

        for (Term papeleta : (ListTerm) termino) {
            resultado.add(convertirLista(papeleta));
        }

        return resultado;
    }

    // Convierte un perfil de Java en una lista de listas de Jason
    static ListTerm convertirAJason(List<List<String>> perfil) {

        ListTerm resultado = ASSyntax.createList();

        for (List<String> papeleta : perfil) {

            ListTerm lista = ASSyntax.createList();

            for (String proyecto : papeleta) {
                lista.add(ASSyntax.createString(proyecto));
            }

            resultado.add(lista);
        }

        return resultado;
    }
}