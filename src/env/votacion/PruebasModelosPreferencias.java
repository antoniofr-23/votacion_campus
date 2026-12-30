package votacion;

import java.util.*;

public class PruebasModelosPreferencias {

    public static void main(String[] args) {

        List<String> eje = List.of("a", "b", "c", "d", "e",
                "f", "g", "h", "i", "j");

        Random aleatorio = new Random(1001);

        Set<List<String>> imparciales = new HashSet<>();
        long distancia03 = 0;
        long distancia07 = 0;

        for (int i = 0; i < 1000; i++) {

            List<String> imparcial =
                    ModelosPreferencias.imparcial(eje, aleatorio);

            List<String> mallows03 =
                    ModelosPreferencias.mallows(eje, 0.3, aleatorio);

            List<String> mallows07 =
                    ModelosPreferencias.mallows(eje, 0.7, aleatorio);

            List<String> unimodal =
                    ModelosPreferencias.unimodal(eje, aleatorio);

            for (List<String> orden :
                    List.of(imparcial, mallows03, mallows07, unimodal)) {

                if (orden.size() != eje.size()
                        || !new HashSet<>(orden).equals(new HashSet<>(eje))) {

                    throw new AssertionError("Orden invalido");
                }
            }

            if (!esUnimodal(unimodal, eje)) {
                throw new AssertionError("Orden no unimodal");
            }

            imparciales.add(imparcial);
            distancia03 += ModelosPreferencias.distanciaKendall(mallows03, eje);
            distancia07 += ModelosPreferencias.distanciaKendall(mallows07, eje);
        }

        comprobar(imparciales.size() > 1, "Cultura imparcial");

        comprobar(distancia03 < distancia07, "Dispersion de Mallows");

        comprobar(ModelosPreferencias.mallows(eje, 0.0, aleatorio).equals(eje),
                "Mallows con dispersion cero");

        System.out.println("[PASS] Ordenes unimodales validos");

        comprobar(ModelosPreferencias.distanciaKendall(eje.reversed(), eje) == 45,
                "Distancia de Kendall");

        comprobar(
                ModelosPreferencias.imparcial(eje, new Random(1001))
                        .equals(ModelosPreferencias.imparcial(eje, new Random(1001)))
                && ModelosPreferencias.mallows(eje, 0.3, new Random(1001))
                        .equals(ModelosPreferencias.mallows(eje, 0.3, new Random(1001)))
                && ModelosPreferencias.unimodal(eje, new Random(1001))
                        .equals(ModelosPreferencias.unimodal(eje, new Random(1001))),
                "Reproducibilidad");

        System.out.println("Todas las pruebas de modelos han pasado correctamente.");
    }

    private static boolean esUnimodal(
            List<String> orden, List<String> eje) {

        int izquierda = 0;
        int derecha = eje.size() - 1;

        for (int i = orden.size() - 1; i >= 0; i--) {

            String peor = orden.get(i);

            if (peor.equals(eje.get(izquierda))) {
                izquierda++;
            } else if (peor.equals(eje.get(derecha))) {
                derecha--;
            } else {
                return false;
            }
        }

        return true;
    }

    private static void comprobar(boolean condicion, String nombre) {

        if (!condicion) {
            throw new AssertionError("[FAIL] " + nombre);
        }

        System.out.println("[PASS] " + nombre);
    }
}