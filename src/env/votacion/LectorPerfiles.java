package votacion;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class LectorPerfiles {

    // Datos temporales utilizados durante la lectura
    private static class DatosPerfil {

        final String[] campos;

        final Map<String, List<String>> preferencias =
                new LinkedHashMap<>();

        final Map<String, Map<String, Double>> utilidades =
                new LinkedHashMap<>();

        final Map<String, List<String>> aprobaciones =
                new LinkedHashMap<>();

        DatosPerfil(String[] campos) {
            this.campos = campos;
        }
    }

    // Recupera todos los perfiles experimentales guardados
    public static Map<String, PerfilesExperimentales.Perfil> cargarTodos()
            throws IOException {

        Path carpeta = Path.of("resultados");

        Map<String, DatosPerfil> datos = new LinkedHashMap<>();

        // Leemos la configuracion general de cada perfil
        try (BufferedReader lector = Files.newBufferedReader(
                carpeta.resolve("perfiles_experimentales.csv"),
                StandardCharsets.UTF_8)) {

            String cabecera = lector.readLine();

            if (!("perfil_id,semilla,modelo,n,m,proyectos,desempate,"
                    + "eje,centro,distancia_kendall_normalizada")
                    .equals(cabecera)) {

                throw new IOException("Cabecera de perfiles invalida");
            }

            String linea;

            while ((linea = lector.readLine()) != null) {

                String[] campos = linea.split(",", -1);

                if (campos.length != 10) {
                    throw new IOException("Fila de perfil invalida");
                }

                if (datos.putIfAbsent(
                        campos[0], new DatosPerfil(campos)) != null) {

                    throw new IOException(
                            "Perfil duplicado: " + campos[0]);
                }
            }
        }

        // Leemos las preferencias, utilidades y aprobaciones
        try (BufferedReader lector = Files.newBufferedReader(
                carpeta.resolve("perfiles_votantes.csv"),
                StandardCharsets.UTF_8)) {

            String cabecera = lector.readLine();

            if (!"perfil_id,votante,preferencias,utilidades,aprobaciones"
                    .equals(cabecera)) {

                throw new IOException("Cabecera de votantes invalida");
            }

            String linea;

            while ((linea = lector.readLine()) != null) {

                String[] campos = linea.split(",", -1);

                if (campos.length != 5) {
                    throw new IOException("Fila de votante invalida");
                }

                DatosPerfil perfil = datos.get(campos[0]);

                if (perfil == null) {
                    throw new IOException(
                            "Perfil desconocido: " + campos[0]);
                }

                String votante = campos[1];

                if (perfil.preferencias.containsKey(votante)) {
                    throw new IOException(
                            "Votante duplicado: " + votante);
                }

                perfil.preferencias.put(
                        votante, separar(campos[2], ">"));

                perfil.aprobaciones.put(
                        votante, separar(campos[4], ";"));

                Map<String, Double> valores = new LinkedHashMap<>();

                for (String utilidad : separar(campos[3], ";")) {

                    String[] partes = utilidad.split(":", -1);

                    if (partes.length != 2) {
                        throw new IOException("Utilidad invalida");
                    }

                    if (valores.putIfAbsent(
                            partes[0],
                            Double.parseDouble(partes[1])) != null) {

                        throw new IOException(
                                "Utilidad duplicada: " + partes[0]);
                    }
                }

                perfil.utilidades.put(
                        votante, Collections.unmodifiableMap(valores));
            }
        }

        // Reconstruimos los perfiles completos
        Map<String, PerfilesExperimentales.Perfil> resultado =
                new LinkedHashMap<>();

        for (DatosPerfil datosPerfil : datos.values()) {

            String[] campos = datosPerfil.campos;

            int n = Integer.parseInt(campos[3]);
            int m = Integer.parseInt(campos[4]);

            List<String> proyectos = separar(campos[5], ">");
            List<String> desempate = separar(campos[6], ">");

            List<String> censo = new ArrayList<>(
                    datosPerfil.preferencias.keySet());

            if (censo.size() != n || proyectos.size() != m
                    || !proyectos.equals(desempate)) {

                throw new IOException(
                        "Configuracion incorrecta: " + campos[0]);
            }

            String modelo = campos[2];

            List<String> eje = separar(campos[7], ">");

            if (modelo.equals("unimodal")) {

                if (!eje.equals(proyectos)) {
                    throw new IOException("Eje unimodal incorrecto");
                }

            } else if (!eje.isEmpty()) {

                throw new IOException("Eje inesperado");
            }

            List<String> centro = separar(campos[8], ">");

            double distancia = campos[9].isEmpty()
                    ? Double.NaN
                    : Double.parseDouble(campos[9]);

            var perfil = new PerfilesExperimentales.Perfil(
                    campos[0],
                    Long.parseLong(campos[1]),
                    modelo,
                    List.copyOf(censo),
                    proyectos,
                    centro,
                    Collections.unmodifiableMap(datosPerfil.preferencias),
                    Collections.unmodifiableMap(datosPerfil.utilidades),
                    Collections.unmodifiableMap(datosPerfil.aprobaciones),
                    distancia);

            resultado.put(perfil.id(), perfil);
        }

        return Collections.unmodifiableMap(resultado);
    }

    // Convierte un campo del CSV en una lista
    private static List<String> separar(
            String campo, String separador) {

        if (campo.isEmpty()) {
            return List.of();
        }

        return List.of(campo.split(separador, -1));
    }
}