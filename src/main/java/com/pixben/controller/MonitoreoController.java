
package com.pixben.controller;

import com.pixben.service.AutenticacionService;
import com.pixben.service.MonitoreoService;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/monitoreo")
public class MonitoreoController {

    private final MonitoreoService monitoreoService;
    private final AutenticacionService autenticacionService;

    public MonitoreoController(
            MonitoreoService monitoreoService,
            AutenticacionService autenticacionService) {
        this.monitoreoService = monitoreoService;
        this.autenticacionService = autenticacionService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> obtenerMetricas(
            @RequestHeader(value = AutenticacionService.HEADER_SESION,
                    required = false) String token) {

        autenticacionService.requerirAdmin(token);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(monitoreoService.obtenerMetricas());
    }
}
