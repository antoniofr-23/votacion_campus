package votacion;

import java.util.*;
import static votacion.AxiomasElectorales.Resultado.*;

public class PruebasAxiomas {

    public static void main(String[] args) {

        List<String> proyectos = List.of("a", "b", "c");
        List<String> tau = List.of("a", "b", "c");

        // Tabla 1: a=biblioteca, b=bicicletas, c=deporte
        Map<String, List<String>> perfil = Map.of(
                "votante1", List.of("a", "b", "c"),
                "votante2", List.of("a", "b", "c"),
                "votante3", List.of("b", "c", "a"),
                "votante4", List.of("b", "c", "a"),
                "votante5", List.of("c", "b", "a"));

        comprobar(AxiomasElectorales.ganadorCondorcet(
                perfil, proyectos).equals(Optional.of("b")),
                "Condorcet: ganador de la tabla 1");

        comprobar(AxiomasElectorales.evaluarCondorcet(
                "pluralidad", perfil, perfil, proyectos, tau) == INCUMPLE,
                "Condorcet: contraejemplo en pluralidad");

        comprobar(AxiomasElectorales.evaluarCondorcet(
                "copeland", perfil, perfil, proyectos, tau) == CUMPLE,
                "Condorcet: Copeland");

        comprobar(AxiomasElectorales.evaluarCondorcet(
                "kemeny", perfil, perfil, proyectos, tau) == CUMPLE,
                "Condorcet: Kemeny");

        Map<String, List<String>> ciclo = Map.of(
                "votante1", List.of("a", "b", "c"),
                "votante2", List.of("b", "c", "a"),
                "votante3", List.of("c", "a", "b"));

        comprobar(AxiomasElectorales.evaluarCondorcet(
                "copeland", ciclo, ciclo, proyectos, tau) == NO_APLICA,
                "Condorcet: ciclo sin ganador");

        // Aprobaciones sinceras que contienen solo la primera opcion
        Map<String, List<String>> aprobaciones = new LinkedHashMap<>();

        for (String votante : perfil.keySet()) {
            aprobaciones.put(votante, List.of(perfil.get(votante).get(0)));
        }

        comprobar(AxiomasElectorales.evaluarCondorcet(
                "aprobacion", perfil, aprobaciones,
                proyectos, tau) == INCUMPLE,
                "Condorcet: aprobaciones y perfil ordinal asociado");

        // Elevamos al ganador de Borda en una papeleta
        Map<String, List<String>> elevado = new LinkedHashMap<>(perfil);

        elevado.put("votante1", List.of("b", "a", "c"));

        comprobar(AxiomasElectorales.evaluarMonotonia(
                "borda", perfil, elevado, proyectos, tau) == CUMPLE,
                "Monotonia: Borda conserva el ganador");

        Map<String, List<String>> apoyoAdicional =
                new LinkedHashMap<>(aprobaciones);

        apoyoAdicional.put("votante3", List.of("b", "a"));

        comprobar(AxiomasElectorales.evaluarMonotonia(
                "aprobacion", aprobaciones, apoyoAdicional,
                proyectos, tau) == CUMPLE,
                "Monotonia: apoyo adicional en aprobacion");

        comprobar(AxiomasElectorales.evaluarMonotonia(
                "borda", perfil, perfil, proyectos, tau) == NO_APLICA,
                "Monotonia: sin modificacion");

        Map<String, List<String>> invalido = new LinkedHashMap<>(perfil);

        invalido.put("votante1", List.of("b", "c", "a"));

        comprobar(AxiomasElectorales.evaluarMonotonia(
                "borda", perfil, invalido, proyectos, tau) == NO_APLICA,
                "Monotonia: se altera el orden de otros proyectos");

        // Contraejemplo de IRV con siete votantes
        Map<String, List<String>> irv = Map.of(
                "votante1", List.of("a", "b", "c"),
                "votante2", List.of("a", "b", "c"),
                "votante3", List.of("b", "a", "c"),
                "votante4", List.of("b", "a", "c"),
                "votante5", List.of("c", "a", "b"),
                "votante6", List.of("c", "b", "a"),
                "votante7", List.of("c", "b", "a"));

        Map<String, List<String>> irvElevado = new LinkedHashMap<>(irv);

        irvElevado.put("votante5", List.of("a", "c", "b"));

        comprobar(AxiomasElectorales.evaluarMonotonia(
                "irv", irv, irvElevado, proyectos, tau) == INCUMPLE,
                "Monotonia: contraejemplo de IRV");
        
                // Ordenes sociales completos
        comprobar(AxiomasElectorales.calcularOrdenSocial(
                "borda", perfil, proyectos, tau)
                .equals(List.of("b", "a", "c")),
                "Orden social: Borda y desempate");

        comprobar(AxiomasElectorales.calcularOrdenSocial(
                "irv", perfil, proyectos, tau)
                .equals(List.of("b", "a", "c")),
                "Orden social: IRV por supervivencia");

        // Perfiles con las mismas comparaciones entre a y b
        Map<String, List<String>> iiaOriginal = Map.of(
                "votante1", List.of("a", "b", "c"),
                "votante2", List.of("b", "a", "c"));

        Map<String, List<String>> iiaTransformado = Map.of(
                "votante1", List.of("a", "b", "c"),
                "votante2", List.of("b", "c", "a"));

        comprobar(AxiomasElectorales.evaluarIIA(
                "borda", iiaOriginal, iiaTransformado,
                proyectos, tau, "a", "b") == INCUMPLE,
                "IIA: contraejemplo en Borda");

        comprobar(AxiomasElectorales.evaluarIIA(
                "dictadura", iiaOriginal, iiaTransformado,
                proyectos, tau, "a", "b") == CUMPLE,
                "IIA: dictadura conserva el orden");

        comprobar(AxiomasElectorales.evaluarIIA(
                "borda", iiaOriginal, iiaTransformado,
                proyectos, tau, "a", "c") == NO_APLICA,
                "IIA: cambia una comparacion individual");

        comprobar(AxiomasElectorales.evaluarIIA(
                "aprobacion", aprobaciones, apoyoAdicional,
                proyectos, tau, "a", "b") == NO_APLICA,
                "IIA: no se aplica a aprobacion");

        // Pruebas de retirada de perdedores
        comprobar(AxiomasElectorales.evaluarRetirada(
                "pluralidad", perfil, proyectos, tau,
                List.of("c")) == INCUMPLE,
                "Retirada: contraejemplo en pluralidad");

        comprobar(AxiomasElectorales.evaluarRetirada(
                "copeland", perfil, proyectos, tau,
                List.of("c")) == CUMPLE,
                "Retirada: Copeland conserva el ganador");

        comprobar(AxiomasElectorales.evaluarRetirada(
                "pluralidad", perfil, proyectos, tau,
                List.of("a")) == NO_APLICA,
                "Retirada: no se puede retirar al ganador");

        comprobar(AxiomasElectorales.evaluarRetirada(
                "aprobacion", aprobaciones, proyectos, tau,
                List.of("c")) == CUMPLE,
                "Retirada: aprobacion restringe las papeletas");

        // Segundo electorado, disjunto del primero
        Map<String, List<String>> segundo = Map.of(
                "votante3", List.of("a", "c", "b"),
                "votante4", List.of("b", "a", "c"),
                "votante5", List.of("c", "b", "a"));

        comprobar(AxiomasElectorales.evaluarConsistencia(
                "borda", iiaOriginal, segundo,
                proyectos, tau) == CUMPLE,
                "Consistencia: Borda");

        comprobar(AxiomasElectorales.evaluarConsistencia(
                "copeland", iiaOriginal, segundo,
                proyectos, tau) == INCUMPLE,
                "Consistencia: contraejemplo en Copeland");

        comprobar(AxiomasElectorales.evaluarConsistencia(
                "borda", iiaOriginal,
                Map.of("votante6", List.of("b", "a", "c")),
                proyectos, tau) == NO_APLICA,
                "Consistencia: ganadores distintos");

        comprobar(AxiomasElectorales.evaluarConsistencia(
                "dictadura", iiaOriginal, segundo,
                proyectos, tau) == NO_APLICA,
                "Consistencia: no se aplica a dictadura");

        System.out.println("Todas las pruebas de axiomas han pasado correctamente.");
    }

    private static void comprobar(boolean condicion, String nombre) {

        if (!condicion) {
            throw new AssertionError("[FAIL] " + nombre);
        }

        System.out.println("[PASS] " + nombre);
    }
}