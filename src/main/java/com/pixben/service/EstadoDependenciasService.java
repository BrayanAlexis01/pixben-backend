
package com.pixben.service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.springframework.boot.actuate.health.CompositeHealthContributor;
import org.springframework.boot.actuate.health.HealthContributor;
import org.springframework.boot.actuate.health.HealthContributorRegistry;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.actuate.health.Status;
import org.springframework.boot.actuate.health.StatusAggregator;
import org.springframework.stereotype.Service;

@Service
public class EstadoDependenciasService {

    private final HealthContributorRegistry registry;
private static final org.slf4j.Logger log =
        org.slf4j.LoggerFactory.getLogger("com.pixben.eventos");
    private Map<String, Object> cache;
    private long ultimaConsulta;

    public EstadoDependenciasService(
            HealthContributorRegistry registry) {
        this.registry = registry;
    }

    public synchronized Map<String, Object> consultarEstado() {

        long ahora = System.nanoTime();

        if (cache != null && ahora - ultimaConsulta
                < TimeUnit.SECONDS.toNanos(60)) {
            return cache;
        }

        Status sql = verificar(registry.getContributor("db"));
        Status mongo = verificar(registry.getContributor("mongo"));

        boolean operativo = Status.UP.equals(sql)
                && Status.UP.equals(mongo);



                if (cache == null
        || !sql.getCode().equals(cache.get("estadoSql"))
        || !mongo.getCode().equals(cache.get("estadoMongoDB"))) {

    if (operativo) {
        log.info("DEPENDENCIAS SQL={} MongoDB={} Estado=UP",
                sql.getCode(), mongo.getCode());
    } else {
        log.warn("DEPENDENCIAS SQL={} MongoDB={} Estado=DEGRADED",
                sql.getCode(), mongo.getCode());
    }
}


        cache = Map.of(
                "estadoSql", sql.getCode(),
                "estadoMongoDB", mongo.getCode(),
                "estadoGeneral", operativo ? "UP" : "DEGRADED",
                "fechaDependencias", Instant.now().toString()
        );

        ultimaConsulta = System.nanoTime();

        return cache;
    }

    private Status verificar(HealthContributor contributor) {
        try {
            if (contributor instanceof HealthIndicator indicador) {
                return indicador.health().getStatus();
            }

            if (contributor instanceof CompositeHealthContributor grupo) {
                return StatusAggregator.getDefault()
                        .getAggregateStatus(grupo.stream()
                                .map(item -> verificar(item.getContributor()))
                                .collect(Collectors.toSet()));
            }

            return Status.UNKNOWN;

        } catch (Exception error) {
            return Status.DOWN;
        }
    }
}
