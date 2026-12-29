package votacion;

import java.util.*;

public class PruebasPresupuesto {

    public static void main(String[] args) {

        // Perfil y costes de la tabla 5 de la memoria
        Map<String, Integer> costes = Map.of(
                "biblioteca", 40,
                "sala_estudio", 15,
                "bicicletas", 20);

        List<String> desempate = List.of(
                "biblioteca", "sala_estudio", "bicicletas");

        Map<String, List<String>> papeletas = Map.of(
                "votante1", List.of("biblioteca", "sala_estudio"),
                "votante2", List.of("biblioteca", "sala_estudio"),
                "votante3", List.of("biblioteca", "sala_estudio"),
                "votante4", List.of("bicicletas"),
                "votante5", List.of("bicicletas"));

        List<String> financiados = ReglasPresupuestarias.calcularVoraz(
                papeletas, costes, 60, desempate);

        comprobar(financiados.equals(List.of("biblioteca", "sala_estudio")),
                "Voraz: selección de la tabla 5");

        int gasto = financiados.stream().mapToInt(costes::get).sum();

        comprobar(gasto == 55, "Voraz: gasto de 55 unidades");

        // Biblioteca no cabe, pero los otros proyectos sí
        comprobar(ReglasPresupuestarias.calcularVoraz(
                papeletas, costes, 35, desempate)
                .equals(List.of("sala_estudio", "bicicletas")),
                "Voraz: continuar tras un proyecto no financiable");

        // Al cambiar tau se altera el desempate entre los dos más apoyados
        comprobar(ReglasPresupuestarias.calcularVoraz(
                papeletas, costes, 40,
                List.of("sala_estudio", "biblioteca", "bicicletas"))
                .equals(List.of("sala_estudio", "bicicletas")),
                "Voraz: desempate tau");

        // La regla voraz también financia proyectos sin apoyos si caben
        comprobar(ReglasPresupuestarias.calcularVoraz(
                Map.of("votante1", List.of()), costes, 20, desempate)
                .equals(List.of("sala_estudio")),
                "Voraz: proyectos sin apoyos");

        // Ningún proyecto cabe en un presupuesto de una unidad
        comprobar(ReglasPresupuestarias.calcularVoraz(
                papeletas, costes, 1, desempate).isEmpty(),
                "Voraz: conjunto vacío factible");

        // MES sobre el mismo perfil de la tabla 5
        List<String> financiadosMES = ReglasPresupuestarias.calcularMES(
                papeletas, costes, 60, desempate);

        comprobar(financiadosMES.equals(List.of("sala_estudio", "bicicletas")),
                "MES: seleccion de la tabla 5");

        int gastoMES = financiadosMES.stream()
                .mapToInt(costes::get).sum();

        comprobar(gastoMES == 35,
                "MES: gasto de 35 unidades");

        comprobar(60 - gastoMES == 25,
                "MES: sobrante de 25 unidades");

        // Igual cuota por partidario: se respeta tau
        comprobar(ReglasPresupuestarias.calcularMES(
                Map.of(
                        "v1", List.of("a", "b"),
                        "v2", List.of("a")),
                Map.of("a", 2, "b", 1),
                6, List.of("b", "a"))
                .equals(List.of("b", "a")),
                "MES: desempate tau");

        // El primer votante se queda con 2;
        // el segundo aporta los 3 restantes
        comprobar(ReglasPresupuestarias.calcularMES(
                Map.of(
                        "v1", List.of("a", "b"),
                        "v2", List.of("b"),
                        "v3", List.of()),
                Map.of("a", 2, "b", 5),
                12, List.of("a", "b"))
                .equals(List.of("a", "b")),
                "MES: redistribucion de cuotas");

        // Tras a, b necesita cuota 3 y c solo 2.5;
        // debe elegirse c
        comprobar(ReglasPresupuestarias.calcularMES(
                Map.of(
                        "v1", List.of("a", "b"),
                        "v2", List.of("b", "c"),
                        "v3", List.of("c")),
                Map.of("a", 2, "b", 5, "c", 5),
                12, List.of("a", "b", "c"))
                .equals(List.of("a", "c")),
                "MES: recalculo de cuotas y saldos");

        // El proyecto cabe en el presupuesto general,
        // pero no en la cuota de su unico partidario
        comprobar(ReglasPresupuestarias.calcularMES(
                Map.of(
                        "v1", List.of("a"),
                        "v2", List.of()),
                Map.of("a", 6),
                10, List.of("a")).isEmpty(),
                "MES: sin completado del presupuesto");

        // No se financian proyectos sin apoyos
        comprobar(ReglasPresupuestarias.calcularMES(
                Map.of(
                        "v1", List.of(),
                        "v2", List.of()),
                Map.of("a", 1),
                10, List.of("a")).isEmpty(),
                "MES: proyectos sin apoyos");

        // Tres votantes con saldo 10/3 y cuotas fraccionarias
        comprobar(ReglasPresupuestarias.calcularMES(
                Map.of(
                        "v1", List.of("a", "b", "c"),
                        "v2", List.of("a", "b", "c"),
                        "v3", List.of("a", "b", "c")),
                Map.of("a", 1, "b", 1, "c", 8),
                10, List.of("b", "a", "c"))
                .equals(List.of("b", "a", "c")),
                "MES: cuotas fraccionarias y gasto completo");

        // B7: comprobar la representacion del escenario presupuestario
        comprobar(!ReglasPresupuestarias.cumpleEJR(
                papeletas, costes, 60, financiados),
                "EJR: voraz incumple la tabla 5");

        comprobar(ReglasPresupuestarias.cumpleEJR(
                papeletas, costes, 60, financiadosMES),
                "EJR: MES cumple la tabla 5");

        var contraejemplo =
                ReglasPresupuestarias.buscarContraejemploEJR(
                        papeletas, costes, 60, financiados)
                        .orElseThrow();

        comprobar(contraejemplo.proyectos().equals(
                        List.of("bicicletas"))
                        && contraejemplo.votantes().equals(
                                List.of("votante4", "votante5")),
                "EJR: contraejemplo de bicicletas");

        // Cada votante recibe un proyecto, pero merece dos
        comprobar(!ReglasPresupuestarias.cumpleEJR(
                Map.of(
                        "v1", List.of("a", "b"),
                        "v2", List.of("a", "b")),
                Map.of("a", 1, "b", 1),
                2, List.of("a")),
                "EJR: incumplimiento con varios proyectos");

        // Basta con que un miembro del grupo tenga
        // representacion suficiente
        comprobar(ReglasPresupuestarias.cumpleEJR(
                Map.of(
                        "v1", List.of("a", "b"),
                        "v2", List.of("a")),
                Map.of("a", 2, "b", 1),
                2, List.of("b")),
                "EJR: representacion mediante otro proyecto aprobado");

        // La cuota exacta permite reclamar el proyecto
        comprobar(!ReglasPresupuestarias.cumpleEJR(
                Map.of(
                        "v1", List.of("a"),
                        "v2", List.of(),
                        "v3", List.of()),
                Map.of("a", 1),
                3, List.of()),
                "EJR: cohesion en el limite exacto");

        // Una cuota de 2/3 no permite reclamar
        // un proyecto que cuesta 1
        comprobar(ReglasPresupuestarias.cumpleEJR(
                Map.of(
                        "v1", List.of("a"),
                        "v2", List.of(),
                        "v3", List.of()),
                Map.of("a", 1),
                2, List.of()),
                "EJR: grupo sin cuota suficiente");

        comprobar(ReglasPresupuestarias.cumpleEJR(
                Map.of(
                        "v1", List.of(),
                        "v2", List.of()),
                Map.of("a", 1),
                2, List.of()),
                "EJR: sin grupos cohesivos");

        boolean rechazo = false;

        try {

            ReglasPresupuestarias.cumpleEJR(
                    papeletas, costes, 60,
                    List.of("biblioteca", "sala_estudio", "bicicletas"));

        } catch (IllegalArgumentException e) {

            rechazo = true;
        }

        comprobar(rechazo,
                "EJR: rechazo de seleccion no factible");

        System.out.println("Todas las pruebas presupuestarias han pasado correctamente.");
    }

    private static void comprobar(boolean condicion, String nombre) {

        if (!condicion) {
            throw new AssertionError("[FAIL] " + nombre);
        }

        System.out.println("[PASS] " + nombre);
    }
}