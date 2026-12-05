package com.pixben.service;

import com.cloudinary.Cloudinary;
import com.pixben.mongo.CatalogoDtf;
import com.pixben.repository.CatalogoDtfRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogoDtfServiceTest {
    @Test
    void conservaInicialesYCacheSinEscribir() {
        var repo = mock(CatalogoDtfRepository.class);
        when(repo.findById("film-dtf")).thenReturn(Optional.empty());
        var servicio = new CatalogoDtfService(repo, mock(ImagenSeguraService.class), mock(Cloudinary.class));
        assertEquals(7, servicio.listar(false).size());
        assertEquals(7, servicio.listar(true).size());
        verify(repo, times(1)).findById("film-dtf");
        verifyNoMoreInteractions(repo);
    }

    @Test
    void ocultarYEliminarNoResucitaLasIniciales() throws Exception {
        var repo = mock(CatalogoDtfRepository.class);
        when(repo.findById("film-dtf")).thenReturn(Optional.empty());
        when(repo.save(any(CatalogoDtf.class))).thenAnswer(inv -> {
            CatalogoDtf d = inv.getArgument(0);
            when(repo.findById("film-dtf")).thenReturn(Optional.of(d));
            return d;
        });
        var servicio = new CatalogoDtfService(repo, mock(ImagenSeguraService.class), mock(Cloudinary.class));
        servicio.editar("stitch", "Stitch", false, null);
        assertEquals(6, servicio.listar(false).size());
        assertEquals(7, servicio.listar(true).size());
        servicio.eliminar("stitch");
        assertEquals(6, servicio.listar(true).size());
        var nuevo = new CatalogoDtfService(repo, mock(ImagenSeguraService.class), mock(Cloudinary.class));
        assertEquals(6, nuevo.listar(true).size());
    }
}
