package com.pixben.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.pixben.mongo.CatalogoDtf;
import com.pixben.mongo.CatalogoDtf.Lamina;
import com.pixben.repository.CatalogoDtfRepository;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogoDtfService {
    private static final String ID = "film-dtf";
    private static final String RUTA = "https://pixben.netlify.app/assets/dtf/";
    private static final int LIMITE = 200;
    private static final long TTL = TimeUnit.MINUTES.toNanos(5);
    private final CatalogoDtfRepository repositorio;
    private final ImagenSeguraService imagenes;
    private final Cloudinary cloudinary;
    private List<Lamina> cache;
    private long actualizado;

    public CatalogoDtfService(CatalogoDtfRepository repositorio, ImagenSeguraService imagenes, Cloudinary cloudinary) {
        this.repositorio = repositorio;
        this.imagenes = imagenes;
        this.cloudinary = cloudinary;
    }

    private static Lamina inicial(String id, String nombre) {
        return new Lamina(id, nombre, RUTA + id + ".webp", RUTA + id + "-mini.webp", true);
    }

    private CatalogoDtf leer() {
        return repositorio.findById(ID).orElseGet(() -> new CatalogoDtf(ID, null, List.of(
                inicial("mickey", "Mickey y amigos"),
                inicial("looney", "Looney Tunes"),
                inicial("stitch", "Stitch y Angel"),
                inicial("kitty", "Hello Kitty"),
                inicial("variados", "Diseños variados"),
                inicial("urbano", "Estilo urbano y anime"),
                inicial("snoopy", "Snoopy"))));
    }

    private List<Lamina> recordar(List<Lamina> laminas) {
        cache = List.copyOf(laminas);
        actualizado = System.nanoTime();
        return cache;
    }

    public synchronized List<Lamina> listar(boolean todas) {
        if (cache == null || System.nanoTime() - actualizado >= TTL) {
            recordar(leer().laminas());
        }
        return todas ? cache : cache.stream().filter(Lamina::visible).toList();
    }

    private String nombreValido(String nombre) {
        String limpio = nombre == null ? "" : nombre.trim();
        if (limpio.isEmpty() || limpio.length() > 100 || limpio.chars().anyMatch(Character::isISOControl))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de lámina inválido");
        return limpio;
    }

    private Lamina subir(String id, String nombre, boolean visible, MultipartFile archivo) throws IOException {
        byte[] bytes = imagenes.validar(archivo);
        if (!"image/webp".equalsIgnoreCase(archivo.getContentType()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Se requiere una imagen WebP");
        Map<?, ?> datos = cloudinary.uploader().upload(bytes, ObjectUtils.asMap(
                "folder", "pixben/dtf", "resource_type", "image",
                "format", "webp", "public_id", UUID.randomUUID().toString(),
                "overwrite", false));
        String url = String.valueOf(datos.get("secure_url"));
        if (!url.startsWith("https://res.cloudinary.com/") || !url.contains("/image/upload/") || !url.endsWith(".webp"))
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se obtuvo una imagen WebP válida");
        String miniatura = url.replace("/image/upload/", "/image/upload/w_420,c_limit,q_auto:good,f_webp/");
        return new Lamina(id, nombre, url, miniatura, visible);
    }

    private void guardar(CatalogoDtf actual, List<Lamina> laminas) {
        cache = null;
        CatalogoDtf guardado = repositorio.save(new CatalogoDtf(ID, actual.version(), List.copyOf(laminas)));
        recordar(guardado.laminas());
    }

    public synchronized Lamina crear(String nombre, boolean visible, MultipartFile archivo) throws IOException {
        String limpio = nombreValido(nombre);
        CatalogoDtf actual = leer();
        if (actual.laminas().size() >= LIMITE)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Límite de 200 láminas alcanzado");
        Lamina nueva = subir(UUID.randomUUID().toString().replace("-", "").substring(0, 12), limpio, visible, archivo);
        List<Lamina> lista = new ArrayList<>(actual.laminas());
        lista.add(nueva);
        guardar(actual, lista);
        return nueva;
    }

    private int indice(List<Lamina> lista, String id) {
        for (int i = 0; i < lista.size(); i++) if (lista.get(i).id().equals(id)) return i;
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Lámina no encontrada");
    }

    public synchronized Lamina editar(String id, String nombre, boolean visible, MultipartFile archivo) throws IOException {
        String limpio = nombreValido(nombre);
        CatalogoDtf actual = leer();
        List<Lamina> lista = new ArrayList<>(actual.laminas());
        int i = indice(lista, id);
        Lamina anterior = lista.get(i);
        Lamina nueva = archivo == null || archivo.isEmpty()
                ? new Lamina(id, limpio, anterior.imagen(), anterior.miniatura(), visible)
                : subir(id, limpio, visible, archivo);
        lista.set(i, nueva);
        guardar(actual, lista);
        return nueva;
    }

    public synchronized void eliminar(String id) {
        CatalogoDtf actual = leer();
        List<Lamina> lista = new ArrayList<>(actual.laminas());
        lista.remove(indice(lista, id));
        guardar(actual, lista);
    }
}
