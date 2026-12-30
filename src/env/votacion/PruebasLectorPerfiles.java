package votacion;

import java.io.IOException;
import java.util.*;

public class PruebasLectorPerfiles {

    public static void main(String[] args) throws IOException {

        Map<String, PerfilesExperimentales.Perfil> perfiles =
                LectorPerfiles.cargarTodos();

        comprobar(perfiles.size() == 720,
                "Lectura de los 720 perfiles");

        int totalVotantes = 0;
        int totalComparados = 0;

        for (int n : PerfilesExperimentales.NUMEROS_VOTANTES) {

            for (int m : PerfilesExperimentales.NUMEROS_PROYECTOS) {

                for (String modelo : PerfilesExperimentales.MODELOS) {

                    for (int semilla = PerfilesExperimentales.SEMILLA_INICIAL;
                         semilla <= PerfilesExperimentales.SEMILLA_FINAL;
                         semilla++) {

                        var original = PerfilesExperimentales.generar(
                                n, m, modelo, semilla);

                        var recuperado = perfiles.get(original.id());

                        if (recuperado == null) {

                            throw new AssertionError(
                                    "Perfil ausente: " + original.id());
                        }

                        if (!original.equals(recuperado)) {

                            throw new AssertionError(
                                    "Perfil diferente: " + original.id());
                        }

                        totalVotantes += recuperado.censo().size();
                        totalComparados++;
                    }
                }
            }
        }

        comprobar(totalVotantes == 31440,
                "Lectura de los 31440 registros individuales");

        comprobar(totalComparados == 720,
                "Coincidencia exacta entre perfiles originales y recuperados");

        System.out.println(
                "Todas las pruebas de lectura han pasado correctamente.");
    }

    private static void comprobar(boolean condicion, String nombre) {

        if (!condicion) {
            throw new AssertionError("[FAIL] " + nombre);
        }

        System.out.println("[PASS] " + nombre);
    }
}