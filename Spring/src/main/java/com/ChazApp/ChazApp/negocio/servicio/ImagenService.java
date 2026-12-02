package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/** Guarda JPG, PNG o WebP verificados mediante su firma binaria. */
@Service
public class ImagenService {

    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private final Path directorio;

    public ImagenService(@Value("${chazapp.imagenes.directorio:./data/imagenes}") String directorio) {
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
    }

    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) throw new PedidoInvalidoException("Selecciona una imagen.");
        if (archivo.getSize() > MAX_BYTES) throw new PedidoInvalidoException("La imagen no puede superar 2 MB.");
        try {
            byte[] cabecera = leerCabecera(archivo);
            String extension = detectarExtension(cabecera);
            validarDecodificable(archivo, extension);
            Files.createDirectories(directorio);
            String nombre = UUID.randomUUID() + "." + extension;
            Path destino = directorio.resolve(nombre).normalize();
            if (!destino.startsWith(directorio)) throw new PedidoInvalidoException("Ruta de imagen inválida.");
            try (InputStream entrada = archivo.getInputStream()) {
                Files.copy(entrada, destino, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + nombre;
        } catch (IOException ex) {
            throw new PedidoInvalidoException("No se pudo guardar la imagen.");
        }
    }

    public void eliminarSiEsSubida(String url) {
        if (url == null || !url.startsWith("/uploads/")) return;
        String nombre = url.substring("/uploads/".length());
        Path ruta = directorio.resolve(nombre).normalize();
        if (!ruta.startsWith(directorio)) return;
        try { Files.deleteIfExists(ruta); } catch (IOException ignored) { }
    }

    private byte[] leerCabecera(MultipartFile archivo) throws IOException {
        try (InputStream in = archivo.getInputStream()) {
            return in.readNBytes(12);
        }
    }

    private void validarDecodificable(MultipartFile archivo, String extension) throws IOException {
        // ImageIO no incluye WebP en el JDK estándar; para WebP se verifica su firma RIFF/WEBP.
        if (!"webp".equals(extension) && ImageIO.read(archivo.getInputStream()) == null) {
            throw new PedidoInvalidoException("El archivo tiene firma de imagen, pero su contenido está dañado.");
        }
    }

    private String detectarExtension(byte[] b) {
        boolean jpg = b.length >= 3 && (b[0] & 0xff) == 0xff && (b[1] & 0xff) == 0xd8 && (b[2] & 0xff) == 0xff;
        boolean png = b.length >= 8 && (b[0] & 0xff) == 0x89 && b[1] == 0x50 && b[2] == 0x4e && b[3] == 0x47;
        boolean webp = b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
        if (jpg) return "jpg";
        if (png) return "png";
        if (webp) return "webp";
        throw new PedidoInvalidoException("Solo se permiten imágenes JPG, PNG o WebP reales.");
    }
}
