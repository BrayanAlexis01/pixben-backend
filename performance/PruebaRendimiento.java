
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

public class PruebaRendimiento {

    record Resultado(int estado, double ms) {}

    public static void main(String[] args) throws Exception {

        int usuarios = Integer.parseInt(args[0]);

        if (usuarios < 1 || usuarios > 100) {
            throw new IllegalArgumentException("Usuarios: entre 1 y 100");
        }

        int peticionesPorUsuario = 5;

        String url = "http://127.0.0.1:8081/productos";

        HttpClient cliente = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        ExecutorService ejecutor =
                Executors.newFixedThreadPool(usuarios);

        CountDownLatch inicio = new CountDownLatch(1);

        List<Future<List<Resultado>>> tareas = new ArrayList<>();
        List<Resultado> resultados = new ArrayList<>();

        System.out.println("=== PIXBEN - PRUEBA DE RENDIMIENTO ===");
        System.out.println("Entorno: Laboratorio local");
        System.out.println("Endpoint: " + url);
        System.out.println("Usuarios virtuales: " + usuarios);

        for (int i = 0; i < usuarios; i++) {

            tareas.add(ejecutor.submit(() -> {

                inicio.await();

                List<Resultado> registros = new ArrayList<>();

                for (int j = 0; j < peticionesPorUsuario; j++) {

                    long tiempo = System.nanoTime();
                    int estado = 0;

                    try {
                        HttpRequest solicitud = HttpRequest.newBuilder()
                                .uri(URI.create(url))
                                .timeout(Duration.ofSeconds(10))
                                .GET()
                                .build();

                        estado = cliente.send(
                                solicitud,
                                HttpResponse.BodyHandlers.discarding()
                        ).statusCode();

                    } catch (Exception e) {
                        estado = 0;
                    }

                    double ms = (System.nanoTime() - tiempo) / 1_000_000.0;

                    registros.add(new Resultado(estado, ms));

                    Thread.sleep(200);
                }

                return registros;
            }));
        }

        long comienzo = System.nanoTime();

        inicio.countDown();

        for (var tarea : tareas) {
            resultados.addAll(tarea.get());
        }

        double duracion = (System.nanoTime() - comienzo) / 1_000_000_000.0;

        ejecutor.shutdown();

        long exitosas = resultados.stream()
                .filter(r -> r.estado() >= 200 && r.estado() < 300)
                .count();

        long errores = resultados.size() - exitosas;

        long limitadas = resultados.stream()
                .filter(r -> r.estado() == 429)
                .count();

        double promedio = resultados.stream()
                .mapToDouble(Resultado::ms)
                .average().orElse(0);

        double[] tiempos = resultados.stream()
                .mapToDouble(Resultado::ms)
                .sorted().toArray();

        int indiceP95 = (int) Math.ceil(tiempos.length * 0.95) - 1;

        System.out.println("--------------------------------------");
        System.out.println("Solicitudes totales: " + resultados.size());
        System.out.println("Solicitudes exitosas: " + exitosas);
        System.out.println("Solicitudes fallidas: " + errores);
        System.out.println("Limitadas HTTP 429: " + limitadas);

        System.out.printf("Porcentaje de errores: %.2f%%%n",
                errores * 100.0 / resultados.size());

        System.out.printf("Tiempo promedio: %.2f ms%n", promedio);
        System.out.printf("Percentil P95: %.2f ms%n", tiempos[indiceP95]);
        System.out.printf("Tiempo maximo: %.2f ms%n", tiempos[tiempos.length - 1]);
        System.out.printf("Solicitudes por segundo: %.2f%n",
                resultados.size() / duracion);

        System.out.println("======================================");
    }
}
