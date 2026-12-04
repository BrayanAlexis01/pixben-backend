package com.pixben.config;

import com.pixben.service.EstadoDependenciasService;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
public class MantenimientoProgramado {

    private static final Logger log =
            LoggerFactory.getLogger("com.pixben.eventos");

    private final EstadoDependenciasService dependencias;

    public MantenimientoProgramado(
            EstadoDependenciasService dependencias) {
        this.dependencias = dependencias;
    }

    @Scheduled(cron = "${pixben.monitoreo.cron:0 0 9 * * *}", zone = "America/Lima")
    public void verificarSistema() {

        Map<String, Object> estado =
                dependencias.consultarEstado();

        log.info(
                "CRON_MONITOREO SQL={} MongoDB={} Estado={} Verificado={}",
                estado.get("estadoSql"),
                estado.get("estadoMongoDB"),
                estado.get("estadoGeneral"),
                estado.get("fechaDependencias")
        );
    }
}
