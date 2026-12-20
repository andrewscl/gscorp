package com.gscorp.dv1.shared;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

public class PrivateImageStorage {

    public record Stored(String key, String contentType, long size) {}

    private final Path baseDir;
    private final long maxBytes;

    public PrivateImageStorage(String baseDir, long maxBytes) {
        this.baseDir = Path.of(baseDir).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
    }

    public Stored store(MultipartFile file, String subDir) {
        if (file == null || file.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Archivo vacío.");
        if (file.getSize() > maxBytes)
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "La imagen es demasiado grande.");

        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(12);
            String[] kind = sniff(head);          // {contentType, extensión}
            if (kind == null)
                throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Solo JPG, PNG o WebP.");

            Path dir = baseDir.resolve(subDir).normalize();
            if (!dir.startsWith(baseDir))
                throw new IllegalArgumentException("Ruta inválida.");
            Files.createDirectories(dir);

            Path target = dir.resolve(UUID.randomUUID() + kind[1]);
            try (InputStream full = file.getInputStream()) {
                Files.copy(full, target);
            } catch (IOException e) {
                Files.deleteIfExists(target);     // no dejar archivos a medias
                throw e;
            }
            String key = baseDir.relativize(target).toString().replace('\\', '/');
            return new Stored(key, kind[0], file.getSize());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Path resolve(String key) {
        Path p = baseDir.resolve(key).normalize();
        if (!p.startsWith(baseDir))
            throw new IllegalArgumentException("Ruta inválida.");
        return p;
    }

    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException | IllegalArgumentException ignored) {
            // borrado de mejor esfuerzo
        }
    }

    private static String[] sniff(byte[] h) {
        if (h.length >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF)
            return new String[] {"image/jpeg", ".jpg"};
        if (h.length >= 4 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G')
            return new String[] {"image/png", ".png"};
        if (h.length >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P')
            return new String[] {"image/webp", ".webp"};
        return null;
    }
}