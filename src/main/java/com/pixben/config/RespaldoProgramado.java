
package com.pixben.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("laboratorio")
public class RespaldoProgramado {

    private static final Logger log =
            LoggerFactory.getLogger("com.pixben.eventos");

    private final DataSource dataSource;

    public RespaldoProgramado(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Scheduled(cron = "${pixben.respaldo.cron:-}")
    public void generarRespaldo() {

        Path temporal = null;

        try (Connection conexion = dataSource.getConnection()) {

            String url = conexion.getMetaData().getURL();

            if (!url.split(";")[0].equals("jdbc:h2:mem:pixben_lab")) {
                log.warn("BACKUP_CANCELADO Base de datos no autorizada");
                return;
            }

            Path directorio = Path.of("backups", "laboratorio")
                    .toAbsolutePath().normalize();

            Files.createDirectories(directorio);

            String fecha = LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"));

            Path archivo = directorio.resolve(
                    "pixben-h2-" + fecha + ".sql");

            temporal = Files.createTempFile(
                    directorio, "respaldo-", ".tmp");

            String ruta = temporal.toString()
                    .replace("\\", "/")
                    .replace("'", "''");

            try (Statement sentencia = conexion.createStatement()) {
                sentencia.execute("SCRIPT TO '" + ruta + "'");
            }

            if (Files.size(temporal) == 0) {
                throw new IllegalStateException("Respaldo vacio");
            }

            Files.move(temporal, archivo);

            log.info("BACKUP_EXITOSO Archivo={} Bytes={}",
                    archivo.getFileName(), Files.size(archivo));

            limpiarRespaldos(directorio);

        } catch (Exception error) {
            log.error("BACKUP_ERROR Tipo={}",
                    error.getClass().getSimpleName());
        } finally {
            if (temporal != null) {
                try {
                    Files.deleteIfExists(temporal);
                } catch (Exception error) {
                    log.warn("BACKUP_TEMPORAL_NO_ELIMINADO");
                }
            }
        }
    }

    private void limpiarRespaldos(Path directorio) {

        try (var archivos = Files.list(directorio)) {

            List<Path> respaldos = archivos
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString()
                            .matches("pixben-h2-\\d{8}-\\d{6}-\\d{3}\\.sql"))
                    .sorted(Comparator.reverseOrder())
                    .toList();

            for (int i = 3; i < respaldos.size(); i++) {
                Files.deleteIfExists(respaldos.get(i));

                log.info("BACKUP_ELIMINADO Archivo={}",
                        respaldos.get(i).getFileName());
            }

        } catch (Exception error) {
            log.warn("BACKUP_LIMPIEZA_ERROR Tipo={}",
                    error.getClass().getSimpleName());
        }
    }
}
