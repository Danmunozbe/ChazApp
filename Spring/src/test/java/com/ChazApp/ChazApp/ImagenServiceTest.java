package com.ChazApp.ChazApp;

import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.negocio.servicio.ImagenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ImagenServiceTest {

    @TempDir Path temp;

    @Test
    void aceptaPngRealYRechazaContenidoFalso() throws Exception {
        ImagenService service = new ImagenService(temp.toString());
        BufferedImage imagen = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ImageIO.write(imagen, "png", salida);
        byte[] png = salida.toByteArray();
        String url = service.guardar(new MockMultipartFile("archivo", "foto.png", "image/png", png));
        assertTrue(url.startsWith("/uploads/"));
        assertEquals(1, Files.list(temp).count());

        assertThrows(PedidoInvalidoException.class,
                () -> service.guardar(new MockMultipartFile("archivo", "mal.png", "image/png", "texto".getBytes())));
    }
}
