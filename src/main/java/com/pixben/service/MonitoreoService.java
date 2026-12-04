
package com.pixben.service;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;

@Service
public class MonitoreoService {

private final MeterRegistry registry;
private final EstadoDependenciasService dependencias;

public MonitoreoService(MeterRegistry registry,
        EstadoDependenciasService dependencias) {
    this.registry = registry;
    this.dependencias = dependencias;
}

    public Map<String, Object> obtenerMetricas() {

        Map<String, Object> datos = new LinkedHashMap<>();

        MemoryUsage memoria = ManagementFactory
                .getMemoryMXBean().getHeapMemoryUsage();

        Collection<Timer> solicitudes = registry
                .find("http.server.requests").timers();

        long total = solicitudes.stream()
                .mapToLong(Timer::count).sum();

        double tiempoTotal = solicitudes.stream()
                .mapToDouble(t -> t.totalTime(TimeUnit.MILLISECONDS))
                .sum();

        long errores = registry.find("http.server.requests")
                .tag("outcome", "SERVER_ERROR")
                .timers().stream()
                .mapToLong(Timer::count).sum();

        Gauge cpu = registry.find("process.cpu.usage").gauge();

        double usoCpu = cpu != null ? cpu.value() : Double.NaN;

        datos.put("estadoBackend", "UP");
        datos.put("cpuPorcentaje",
                Double.isFinite(usoCpu) && usoCpu >= 0
                        ? redondear(usoCpu * 100) : null);

        datos.put("memoriaUsadaMB",
                redondear(memoria.getUsed() / 1048576.0));

        datos.put("memoriaMaximaMB",
                memoria.getMax() > 0
                        ? redondear(memoria.getMax() / 1048576.0)
                        : null);

        datos.put("memoriaPorcentaje",
                memoria.getMax() > 0
                        ? redondear(memoria.getUsed() * 100.0
                                / memoria.getMax())
                        : null);

        datos.put("uptimeSegundos", ManagementFactory
                .getRuntimeMXBean().getUptime() / 1000);

        datos.put("solicitudesTotales", total);
        datos.put("erroresServidor", errores);

        datos.put("tiempoPromedioMs",
                total > 0 ? redondear(tiempoTotal / total) : null);

        datos.put("fecha", Instant.now().toString());
        datos.putAll(dependencias.consultarEstado());
        return datos;
    }

    private double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
