package votacion;

import java.util.*;

public class PruebasPerfilesExperimentales {

    public static void main(String[] args) {

        Set<String> identificadores = new HashSet<>();

        int total = 0;

        for (int n : PerfilesExperimentales.NUMEROS_VOTANTES) {

            for (int m : PerfilesExperimentales.NUMEROS_PROYECTOS) {

                for (String modelo : PerfilesExperimentales.MODELOS) {

                    for (int semilla = PerfilesExperimentales.SEMILLA_INICIAL;
                         semilla <= PerfilesExperimentales.SEMILLA_FINAL;
                         semilla++) {

                        var perfil = PerfilesExperimentales.generar(
                                n, m, modelo, semilla);

                        validarPerfil(perfil, n, m);

                        if (!identificadores.add(perfil.id())) {
                            throw new AssertionError(
                                    "Identificador duplicado: " + perfil.id());
                        }

                        total++;
                    }
                }
            }
        }

        comprobar(total == 720,
                "Generacion de los 720 perfiles");

        comprobar(identificadores.size() == 720,
                "Identificadores unicos");

        System.out.println("[PASS] Preferencias completas y validas");
        System.out.println("[PASS] Utilidades compatibles con las preferencias");
        System.out.println("[PASS] Aprobaciones coherentes con el umbral");
        System.out.println("[PASS] Centros y distancias de Mallows validos");

        // Comprobamos la reproducibilidad de los cuatro modelos
        for (String modelo : PerfilesExperimentales.MODELOS) {

            var primero = PerfilesExperimentales.generar(
                    101, 10, modelo, 1001);

            // Generamos otro escenario antes de repetir
            PerfilesExperimentales.generar(
                    25, 5, modelo, 1020);

            var segundo = PerfilesExperimentales.generar(
                    101, 10, modelo, 1001);

            comprobar(primero.equals(segundo),
                    "Reproducibilidad: " + modelo);
        }

        long preferencias = PerfilesExperimentales.derivarSemilla(
                1001, 5, 3, "imparcial", "preferencias", 1);

        long utilidades = PerfilesExperimentales.derivarSemilla(
                1001, 5, 3, "imparcial", "utilidades", 1);

        long otroVotante = PerfilesExperimentales.derivarSemilla(
                1001, 5, 3, "imparcial", "preferencias", 2);

        comprobar(preferencias != utilidades
                        && preferencias != otroVotante
                        && utilidades != otroVotante,
                "Separacion de flujos aleatorios");

        System.out.println(
                "Todas las pruebas de perfiles han pasado correctamente.");
    }

    private static void validarPerfil(
            PerfilesExperimentales.Perfil perfil,
            int n,
            int m) {

        Set<String> censo = new HashSet<>(perfil.censo());
        Set<String> proyectos = new HashSet<>(perfil.proyectos());

        if (perfil.censo().size() != n
                || censo.size() != n
                || perfil.proyectos().size() != m
                || proyectos.size() != m
                || !perfil.preferencias().keySet().equals(censo)
                || !perfil.utilidades().keySet().equals(censo)
                || !perfil.aprobaciones().keySet().equals(censo)) {

            throw new AssertionError("Dimensiones invalidas");
        }

        for (String votante : perfil.censo()) {

            List<String> orden = perfil.preferencias().get(votante);

            Map<String, Double> utilidades =
                    perfil.utilidades().get(votante);

            List<String> aprobaciones =
                    perfil.aprobaciones().get(votante);

            if (orden.size() != m
                    || !new HashSet<>(orden).equals(proyectos)
                    || !utilidades.keySet().equals(proyectos)) {

                throw new AssertionError("Preferencia invalida");
            }

            double anterior = Double.POSITIVE_INFINITY;

            List<String> aprobacionesEsperadas = new ArrayList<>();

            for (String proyecto : orden) {

                double utilidad = utilidades.get(proyecto);

                if (!(utilidad >= 0 && utilidad <= 1)
                        || utilidad >= anterior) {

                    throw new AssertionError("Utilidad invalida");
                }

                anterior = utilidad;

                if (utilidad >= 0.5) {
                    aprobacionesEsperadas.add(proyecto);
                }
            }

            if (utilidades.get(orden.getFirst()) != 1.0
                    || utilidades.get(orden.getLast()) != 0.0) {

                throw new AssertionError("Extremos cardinales invalidos");
            }

            if (!aprobacionesEsperadas.equals(aprobaciones)) {
                throw new AssertionError("Aprobaciones invalidas");
            }
        }

        // Comprobamos los datos adicionales de Mallows
        if (perfil.modelo().startsWith("mallows")) {

            double distancia = perfil.distanciaKendallNormalizada();

            if (perfil.centro().size() != m
                    || !new HashSet<>(perfil.centro()).equals(proyectos)
                    || !(distancia >= 0 && distancia <= 1)) {

                throw new AssertionError("Datos de Mallows invalidos");
            }

        } else {

            if (!perfil.centro().isEmpty()
                    || !Double.isNaN(perfil.distanciaKendallNormalizada())) {

                throw new AssertionError("Centro inesperado");
            }
        }
    }

    private static void comprobar(boolean condicion, String nombre) {

        if (!condicion) {
            throw new AssertionError("[FAIL] " + nombre);
        }

        System.out.println("[PASS] " + nombre);
    }
}