package votacion;

import java.util.*;

public class ModelosPreferencias {

    // Cultura imparcial: todos los ordenes tienen la misma probabilidad
    public static List<String> imparcial(
            List<String> proyectos, Random aleatorio) {

        List<String> orden = new ArrayList<>(proyectos);
        Collections.shuffle(orden, aleatorio);
        return orden;
    }

    // Mallows con distancia de Kendall e insercion repetida
    public static List<String> mallows(
            List<String> centro, double phi, Random aleatorio) {

        if (!(phi >= 0 && phi <= 1)) {
            throw new IllegalArgumentException("Dispersion invalida");
        }

        List<String> orden = new ArrayList<>();

        for (String proyecto : centro) {

            int j = orden.size();
            double suma = 0;
            double peso = 1;

            for (int k = 0; k <= j; k++) {
                suma += peso;
                peso *= phi;
            }

            double sorteo = aleatorio.nextDouble() * suma;
            int k = 0;
            peso = 1;

            while (k < j && sorteo >= peso) {
                sorteo -= peso;
                k++;
                peso *= phi;
            }

            // Adelantamos k posiciones desde el final
            orden.add(j - k, proyecto);
        }

        return orden;
    }

    // Unimodal: escogemos el peor proyecto entre los extremos del eje
    public static List<String> unimodal(
            List<String> eje, Random aleatorio) {

        List<String> orden = new ArrayList<>();

        int izquierda = 0;
        int derecha = eje.size() - 1;

        while (izquierda < derecha) {

            String peor = aleatorio.nextBoolean()
                    ? eje.get(izquierda++)
                    : eje.get(derecha--);

            orden.add(0, peor);
        }

        if (izquierda == derecha) {
            orden.add(0, eje.get(izquierda));
        }

        return orden;
    }

    // Numero de pares ordenados de forma distinta al centro
    public static int distanciaKendall(
            List<String> orden, List<String> centro) {

        int distancia = 0;

        for (int i = 0; i < centro.size(); i++) {
            for (int j = i + 1; j < centro.size(); j++) {

                if (orden.indexOf(centro.get(i))
                        > orden.indexOf(centro.get(j))) {

                    distancia++;
                }
            }
        }

        return distancia;
    }
}