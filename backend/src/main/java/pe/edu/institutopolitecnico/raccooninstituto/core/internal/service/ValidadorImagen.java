package pe.edu.institutopolitecnico.raccooninstituto.core.internal.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;

import pe.edu.institutopolitecnico.raccooninstituto.core.internal.dto.TipoRecursoVisual;

/** Valida y vuelve a codificar la imagen; no conserva metadatos del archivo original. */
public final class ValidadorImagen {
    private ValidadorImagen() {}

    public record Imagen(byte[] contenido, String tipoMime, int ancho, int alto) {}

    public static final class ImagenInvalida extends Exception {
        private final int estado;
        public ImagenInvalida(int estado, String mensaje) {
            super(mensaje);
            this.estado = estado;
        }
        public int estado() { return estado; }
    }

    public static Imagen validar(TipoRecursoVisual tipo, String mime, byte[] original)
            throws ImagenInvalida {
        if (original.length > tipo.maxBytes()) {
            throw new ImagenInvalida(413, "Archivo demasiado grande");
        }
        if (original.length == 0) {
            throw new ImagenInvalida(400, "Imagen vacia");
        }
        if (!"image/png".equals(mime) && !"image/jpeg".equals(mime)) {
            throw new ImagenInvalida(415, "Formato no permitido");
        }
        if (tipo == TipoRecursoVisual.FAVICON && !"image/png".equals(mime)) {
            throw new ImagenInvalida(415, "El favicon debe ser PNG");
        }
        String formato = "image/png".equals(mime) ? "png" : "jpeg";
        BufferedImage decodificada = null;
        BufferedImage limpia = null;
        try (var entrada = new MemoryCacheImageInputStream(new ByteArrayInputStream(original))) {
            Iterator<ImageReader> lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) {
                throw new ImagenInvalida(400, "Contenido de imagen invalido");
            }
            ImageReader lector = lectores.next();
            int ancho;
            int alto;
            try {
                String detectado = lector.getFormatName().toLowerCase(Locale.ROOT);
                if (!formato.equals(detectado) && !(formato.equals("jpeg") && detectado.equals("jpg"))) {
                    throw new ImagenInvalida(415, "El formato real no coincide con el declarado");
                }
                entrada.seek(0);
                lector.setInput(entrada, true, true);
                ancho = lector.getWidth(0);
                alto = lector.getHeight(0);
                if (ancho < 1 || alto < 1 || ancho > tipo.maxDimension() || alto > tipo.maxDimension()) {
                    throw new ImagenInvalida(400, "Dimensiones de imagen no permitidas");
                }
                if (tipo == TipoRecursoVisual.FAVICON && ancho != alto) {
                    throw new ImagenInvalida(400, "El favicon debe ser cuadrado");
                }
                decodificada = lector.read(0);
            } finally {
                lector.dispose();
            }
            if (decodificada == null || decodificada.getWidth() != ancho || decodificada.getHeight() != alto) {
                throw new ImagenInvalida(400, "No se pudo decodificar la imagen");
            }
            limpia = new BufferedImage(ancho, alto, formato.equals("png")
                    ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
            Graphics2D g = limpia.createGraphics();
            try {
                if (formato.equals("jpeg")) {
                    g.setColor(Color.WHITE);
                    g.fillRect(0, 0, ancho, alto);
                }
                g.drawImage(decodificada, 0, 0, null);
            } finally {
                g.dispose();
            }
            var salida = new ByteArrayOutputStream();
            Iterator<ImageWriter> escritores = ImageIO.getImageWritersByFormatName(formato);
            if (!escritores.hasNext()) {
                throw new IllegalStateException("No existe codificador de imagen " + formato);
            }
            ImageWriter escritor = escritores.next();
            try (var destino = new MemoryCacheImageOutputStream(salida)) {
                escritor.setOutput(destino);
                escritor.write(null, new IIOImage(limpia, null, null), escritor.getDefaultWriteParam());
                destino.flush();
            } finally {
                escritor.dispose();
            }
            byte[] resultado = salida.toByteArray();
            if (resultado.length > tipo.maxBytes()) {
                throw new ImagenInvalida(413, "La imagen normalizada excede el limite de almacenamiento");
            }
            return new Imagen(resultado, mime, ancho, alto);
        } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException e) {
            throw new ImagenInvalida(400, "Imagen danada o no compatible");
        } finally {
            if (decodificada != null) decodificada.flush();
            if (limpia != null) limpia.flush();
        }
    }
}
