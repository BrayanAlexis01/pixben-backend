package com.pixben.mongo;

import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "catalogo_dtf")
public record CatalogoDtf(@Id String id, @Version Long version, List<Lamina> laminas) {
    public record Lamina(String id, String nombre, String imagen, String miniatura, boolean visible) {}
}
