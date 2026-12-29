package votacion;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

import static votacion.AxiomasElectorales.Resultado.*;

public class AnalisisAxiomas {

    private static final List<String> PROYECTOS = List.of("a", "b", "c");
    private static final List<String> TAU = PROYECTOS;

    private static final List<String> REGLAS = List.of(
            "pluralidad", "borda", "copeland", "kemeny", "irv", "dictadura");

    private static final List<List<String>> ORDENES = List.of(
            List.of("a", "b", "c"),
            List.of("a", "c", "b"),
            List.of("b", "a", "c"),
            List.of("b", "c", "a"),
            List.of("c", "a", "b"),
            List.of("c", "b", "a"));

    private record Perfil(String id, Map<String, List<String>> votos) {

        int n() {
            return votos.size();
        }
    }

    private record Clave(String regla, String axioma, int n1, int n2) {}

    private static class Recuento {
        long cumple, incumple, noAplica;
        String primerContraejemplo = "";
    }

    private final Map<Clave, Recuento> resumen = new LinkedHashMap<>();

    private long numeroCaso;
    private PrintWriter casos;

    public static void main(String[] args) throws IOException {

        new AnalisisAxiomas().ejecutar();
    }

    // Enumera los 6^n perfiles conservando la identidad de cada votante
    private List<Perfil> generarPerfiles(int n) {

        int total = 1;

        for (int i = 0; i < n; i++) {
            total *= ORDENES.size();
        }

        List<Perfil> perfiles = new ArrayList<>();

        for (int codigo = 0; codigo < total; codigo++) {

            int restante = codigo;

            Map<String, List<String>> votos = new LinkedHashMap<>();

            for (int i = 1; i <= n; i++) {

                votos.put("votante" + i,
                        ORDENES.get(restante % ORDENES.size()));

                restante /= ORDENES.size();
            }

            perfiles.add(new Perfil(n + "_" + codigo, votos));
        }

        return perfiles;
    }

    private void ejecutar() throws IOException {

        Path carpeta = Path.of("resultados");

        Files.createDirectories(carpeta);

        List<Perfil> todos = new ArrayList<>();

        try (PrintWriter catalogo =
                     abrir(carpeta.resolve("axiomas_perfiles.csv"))) {

            catalogo.println("perfil_id,n,m,ordenes,tau");

            for (int n = 1; n <= 3; n++) {

                List<Perfil> perfiles = generarPerfiles(n);

                todos.addAll(perfiles);

                for (Perfil perfil : perfiles) {

                    StringJoiner ordenes = new StringJoiner("|");

                    perfil.votos().forEach((v, orden) ->
                            ordenes.add(v + ":" + String.join(">", orden)));

                    catalogo.println(perfil.id() + "," + n + ",3,"
                            + ordenes + ",a>b>c");
                }

                System.out.println("Perfiles con " + n
                        + " votantes: " + perfiles.size());
            }

            comprobarEscritura(catalogo);
        }

        try (PrintWriter salida =
                     abrir(carpeta.resolve("axiomas_casos.csv"))) {

            casos = salida;

            casos.println("caso_id,regla,axioma,n1,n2,perfil1,"
                    + "perfil2,transformacion,resultado");

            for (String regla : REGLAS) {

                for (int n = 1; n <= 3; n++) {

                    final int cantidad = n;

                    List<Perfil> perfiles = todos.stream()
                            .filter(p -> p.n() == cantidad).toList();

                    analizarPerfiles(regla, perfiles, n);
                    analizarIIA(regla, perfiles, n);
                }

                if (!"dictadura".equals(regla)) {
                    analizarConsistencia(regla, todos);
                }

                System.out.println("Analisis completado: " + regla);
            }

            comprobarEscritura(casos);
        }

        try (PrintWriter salida =
                     abrir(carpeta.resolve("axiomas_resumen.csv"))) {

            salida.println("regla,axioma,n1,n2,total,aplicables,"
                    + "cumple,incumple,no_aplica,primer_contraejemplo");

            for (var entrada : resumen.entrySet()) {

                Clave k = entrada.getKey();
                Recuento r = entrada.getValue();

                long aplicables = r.cumple + r.incumple;

                salida.println(k.regla() + "," + k.axioma() + ","
                        + k.n1() + "," + k.n2() + ","
                        + (aplicables + r.noAplica) + "," + aplicables + ","
                        + r.cumple + "," + r.incumple + "," + r.noAplica + ","
                        + r.primerContraejemplo);
            }

            comprobarEscritura(salida);
        }

        System.out.println("Perfiles enumerados: " + todos.size());
        System.out.println("Comprobaciones realizadas: " + numeroCaso);
        System.out.println("Resultados guardados en la carpeta resultados.");
    }

    private void analizarPerfiles(
            String regla, List<Perfil> perfiles, int n) {

        Clave condorcet = new Clave(regla, "condorcet", n, 0);
        Clave monotonia = new Clave(regla, "monotonia", n, 0);
        Clave retirada = new Clave(regla, "retirada", n, 0);

        resumen.putIfAbsent(monotonia, new Recuento());

        for (Perfil perfil : perfiles) {

            String ganador = ReglasVotacion.calcularGanador(
                    regla, perfil.votos(), PROYECTOS, TAU);

            List<String> orden = AxiomasElectorales.calcularOrdenSocial(
                    regla, perfil.votos(), PROYECTOS, TAU);

            if (!orden.get(0).equals(ganador)) {

                throw new IllegalStateException(
                        "Orden social incompatible con el ganador");
            }

            registrar(condorcet, perfil, null, "-",
                    AxiomasElectorales.evaluarCondorcet(
                            regla, perfil.votos(), perfil.votos(),
                            PROYECTOS, TAU));

            // Todas las elevaciones individuales posibles del ganador
            for (var voto : perfil.votos().entrySet()) {

                int posicion = voto.getValue().indexOf(ganador);

                for (int nueva = 0; nueva < posicion; nueva++) {

                    List<String> elevado = new ArrayList<>(voto.getValue());

                    elevado.remove(ganador);
                    elevado.add(nueva, ganador);

                    Map<String, List<String>> transformado =
                            new LinkedHashMap<>(perfil.votos());

                    transformado.put(voto.getKey(), elevado);

                    registrar(monotonia, perfil, null,
                            voto.getKey() + ":" + ganador + ":" + nueva,
                            AxiomasElectorales.evaluarMonotonia(
                                    regla, perfil.votos(), transformado,
                                    PROYECTOS, TAU));
                }
            }

            // Todos los subconjuntos no vacios de proyectos perdedores
            List<String> perdedores = new ArrayList<>(PROYECTOS);

            perdedores.remove(ganador);

            for (int mascara = 1;
                    mascara < (1 << perdedores.size()); mascara++) {

                List<String> retirados = new ArrayList<>();

                for (int i = 0; i < perdedores.size(); i++) {

                    if ((mascara & (1 << i)) != 0) {
                        retirados.add(perdedores.get(i));
                    }
                }

                registrar(retirada, perfil, null,
                        String.join("|", retirados),
                        AxiomasElectorales.evaluarRetirada(
                                regla, perfil.votos(), PROYECTOS,
                                TAU, retirados));
            }
        }
    }

    // Pares distintos de perfiles del mismo tamano
    private void analizarIIA(
            String regla, List<Perfil> perfiles, int n) {

        Clave clave = new Clave(regla, "iia", n, n);

        for (int i = 0; i < perfiles.size(); i++) {

            Perfil original = perfiles.get(i);

            for (int j = i + 1; j < perfiles.size(); j++) {

                Perfil transformado = perfiles.get(j);

                for (int a = 0; a < PROYECTOS.size(); a++) {

                    for (int b = a + 1; b < PROYECTOS.size(); b++) {

                        String x = PROYECTOS.get(a);
                        String y = PROYECTOS.get(b);

                        registrar(clave, original, transformado, x + "|" + y,
                                AxiomasElectorales.evaluarIIA(
                                        regla, original.votos(),
                                        transformado.votos(),
                                        PROYECTOS, TAU, x, y));
                    }
                }
            }
        }
    }

    // Combina electorados de hasta tres votantes cada uno
    private void analizarConsistencia(
            String regla, List<Perfil> perfiles) {

        for (int i = 0; i < perfiles.size(); i++) {

            Perfil primero = perfiles.get(i);

            for (int j = i; j < perfiles.size(); j++) {

                Perfil segundo = perfiles.get(j);

                Map<String, List<String>> disjunto = new LinkedHashMap<>();

                int identificador = primero.n() + 1;

                for (List<String> voto : segundo.votos().values()) {

                    disjunto.put("votante" + identificador++, voto);
                }

                Clave clave = new Clave(
                        regla, "consistencia", primero.n(), segundo.n());

                registrar(clave, primero, segundo, "union",
                        AxiomasElectorales.evaluarConsistencia(
                                regla, primero.votos(), disjunto,
                                PROYECTOS, TAU));
            }
        }
    }

    private void registrar(
            Clave clave,
            Perfil primero,
            Perfil segundo,
            String transformacion,
            AxiomasElectorales.Resultado resultado) {

        numeroCaso++;

        Recuento r = resumen.computeIfAbsent(clave, k -> new Recuento());

        if (resultado == NO_APLICA) {
            r.noAplica++;
            return;
        }

        if (resultado == CUMPLE) {

            r.cumple++;

        } else {

            r.incumple++;

            if (r.primerContraejemplo.isEmpty()) {

                r.primerContraejemplo = String.valueOf(numeroCaso);
            }
        }

        // Guardamos todos los casos aplicables
        // Los no aplicables se cuentan aparte en el resumen
        casos.println(numeroCaso + "," + clave.regla() + ","
                + clave.axioma() + "," + clave.n1() + ","
                + clave.n2() + "," + primero.id() + ","
                + (segundo == null ? "" : segundo.id()) + ","
                + transformacion + "," + resultado);
    }

    private static PrintWriter abrir(Path archivo) throws IOException {

        return new PrintWriter(
                Files.newBufferedWriter(archivo, StandardCharsets.UTF_8));
    }

    private static void comprobarEscritura(
            PrintWriter salida) throws IOException {

        if (salida.checkError()) {
            throw new IOException("Error de escritura CSV");
        }
    }
}