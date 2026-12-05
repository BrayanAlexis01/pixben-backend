package com.pixben.controller;

import com.pixben.mongo.CatalogoDtf.Lamina;
import com.pixben.service.AutenticacionService;
import com.pixben.service.CatalogoDtfService;
import java.io.IOException;
import java.util.List;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/dtf/laminas")
public class CatalogoDtfController {
    private final CatalogoDtfService servicio;
    private final AutenticacionService autenticacion;

    public CatalogoDtfController(CatalogoDtfService servicio, AutenticacionService autenticacion) {
        this.servicio = servicio;
        this.autenticacion = autenticacion;
    }

    @GetMapping
    public ResponseEntity<List<Lamina>> publicas() {
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofSeconds(60)).cachePublic())
                .body(servicio.listar(false));
    }

    @GetMapping("/admin")
    public ResponseEntity<List<Lamina>> administrar(@RequestHeader(AutenticacionService.HEADER_SESION) String token) {
        autenticacion.requerirAdmin(token);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(servicio.listar(true));
    }

    @PostMapping(value = "/admin", consumes = "multipart/form-data")
    public Lamina crear(@RequestHeader(AutenticacionService.HEADER_SESION) String token,
            @RequestParam("nombre") String nombre, @RequestParam("visible") boolean visible,
            @RequestParam("archivo") MultipartFile archivo) throws IOException {
        autenticacion.requerirAdmin(token);
        return servicio.crear(nombre, visible, archivo);
    }

    @PutMapping(value = "/admin/{id}", consumes = "multipart/form-data")
    public Lamina editar(@RequestHeader(AutenticacionService.HEADER_SESION) String token,
            @PathVariable String id, @RequestParam("nombre") String nombre,
            @RequestParam("visible") boolean visible,
            @RequestParam(value = "archivo", required = false) MultipartFile archivo) throws IOException {
        autenticacion.requerirAdmin(token);
        return servicio.editar(id, nombre, visible, archivo);
    }

    @DeleteMapping("/admin/{id}")
    public ResponseEntity<Void> eliminar(@RequestHeader(AutenticacionService.HEADER_SESION) String token,
            @PathVariable String id) {
        autenticacion.requerirAdmin(token);
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
