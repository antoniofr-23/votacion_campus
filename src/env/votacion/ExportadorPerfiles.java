package votacion;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class ExportadorPerfiles {

    public static void main(String[] args) throws IOException {

        Path carpeta = Path.of("resultados");

        Files.createDirectories(carpeta);

        Path archivoPerfiles =
                carpeta.resolve("perfiles_experimentales.csv");

        Path archivoVotantes =
                carpeta.resolve("perfiles_votantes.csv");

        int totalPerfiles = 0;
        int totalVotantes = 0;

        try (BufferedWriter perfiles = Files.newBufferedWriter(
                    archivoPerfiles, StandardCharsets.UTF_8);

             BufferedWriter votantes = Files.newBufferedWriter(
                    archivoVotantes, StandardCharsets.UTF_8)) {

            perfiles.write(
                    "perfil_id,semilla,modelo,n,m,proyectos,desempate,"
                    + "eje,centro,distancia_kendall_normalizada\n");

            votantes.write(
                    "perfil_id,votante,preferencias,utilidades,aprobaciones\n");

            // Recorremos todas las configuraciones de la memoria
            for (int n : PerfilesExperimentales.NUMEROS_VOTANTES) {

                for (int m : PerfilesExperimentales.NUMEROS_PROYECTOS) {

                    for (String modelo : PerfilesExperimentales.MODELOS) {

                        for (int semilla = PerfilesExperimentales.SEMILLA_INICIAL;
                             semilla <= PerfilesExperimentales.SEMILLA_FINAL;
                             semilla++) {

                            var perfil = PerfilesExperimentales.generar(
                                    n, m, modelo, semilla);

                            escribirPerfil(perfiles, perfil);

                            for (String votante : perfil.censo()) {

                                escribirVotante(
                                        votantes, perfil, votante);

                                totalVotantes++;
                            }

                            totalPerfiles++;
                        }
                    }
                }
            }
        }

        System.out.println("Perfiles exportados: " + totalPerfiles);
        System.out.println("Votantes exportados: " + totalVotantes);
        System.out.println("Archivo: " + archivoPerfiles);
        System.out.println("Archivo: " + archivoVotantes);
    }

    // Guarda la configuracion general de un perfil
    private static void escribirPerfil(
            BufferedWriter salida,
            PerfilesExperimentales.Perfil perfil) throws IOException {

        String eje = perfil.modelo().equals("unimodal")
                ? String.join(">", perfil.proyectos())
                : "";

        String distancia = Double.isNaN(
                perfil.distanciaKendallNormalizada())
                ? ""
                : Double.toString(perfil.distanciaKendallNormalizada());

        String fila = String.join(",",
                perfil.id(),
                String.valueOf(perfil.semilla()),
                perfil.modelo(),
                String.valueOf(perfil.censo().size()),
                String.valueOf(perfil.proyectos().size()),
                String.join(">", perfil.proyectos()),
                String.join(">", perfil.desempate()),
                eje,
                String.join(">", perfil.centro()),
                distancia);

        salida.write(fila + "\n");
    }

    // Guarda los datos individuales de un votante
    private static void escribirVotante(
            BufferedWriter salida,
            PerfilesExperimentales.Perfil perfil,
            String votante) throws IOException {

        List<String> preferencias =
                perfil.preferencias().get(votante);

        Map<String, Double> utilidades =
                perfil.utilidades().get(votante);

        List<String> aprobaciones =
                perfil.aprobaciones().get(votante);

        // Conservamos la precision completa de las utilidades
        StringJoiner valores = new StringJoiner(";");

        for (String proyecto : preferencias) {

            valores.add(proyecto + ":"
                    + Double.toString(utilidades.get(proyecto)));
        }

        String fila = String.join(",",
                perfil.id(),
                votante,
                String.join(">", preferencias),
                valores.toString(),
                String.join(";", aprobaciones));

        salida.write(fila + "\n");
    }
}