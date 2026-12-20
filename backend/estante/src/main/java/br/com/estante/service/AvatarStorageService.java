package br.com.estante.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

@Service
public class AvatarStorageService {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024; //5MB
    private static final String AVATAR_URL_PATH = "/uploads/avatars/";
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif"
    );

    private final Path avatarDir;
    private final String baseUrl;

    public AvatarStorageService(
            @Value("${app.upload.dir:uploads}") String uploadDir,
            @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.avatarDir = Paths.get(uploadDir, "avatars").toAbsolutePath().normalize();
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        try {
            Files.createDirectories(this.avatarDir);
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível criar o diretório de uploads de avatares", e);
        }
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Envie um arquivo de imagem.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(HttpStatus.valueOf(413), "A imagem deve ter no máximo 5 MB.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato inválido. Use JPG, PNG, WebP ou GIF.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erro ao ler o arquivo enviado.");
        }

        String ext = detectExtension(bytes);
        if (ext == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O arquivo enviado não é uma imagem válida.");
        }

        String filename = UUID.randomUUID() + ext;
        Path target = avatarDir.resolve(filename).normalize();
        if (!avatarDir.equals(target.getParent())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome de arquivo inválido.");
        }

        try {
            Files.write(target, bytes);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erro ao salvar a imagem no servidor.");
        }

        return baseUrl + AVATAR_URL_PATH + filename;
    }

    public void deleteByUrlNow(String avatarUrl) {
        Path target = resolveLocalAvatar(avatarUrl);
        if (target == null) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
        }
    }

    public void deleteByUrlAfterCommit(String avatarUrl) {
        if (resolveLocalAvatar(avatarUrl) == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteByUrlNow(avatarUrl);
                }
            });
        } else {
            deleteByUrlNow(avatarUrl);
        }
    }

    private Path resolveLocalAvatar(String avatarUrl) {
        if (avatarUrl == null || avatarUrl.isBlank()) {
            return null;
        }

        String filename;
        String fullPrefix = baseUrl + AVATAR_URL_PATH;
        if (avatarUrl.startsWith(fullPrefix)) {
            filename = avatarUrl.substring(fullPrefix.length());
        } else if (avatarUrl.startsWith(AVATAR_URL_PATH)) {
            filename = avatarUrl.substring(AVATAR_URL_PATH.length());
        } else {
            return null;
        }

        if (filename.isBlank() || filename.contains("/") || filename.contains("\\") || filename.contains("..")) {
            return null;
        }

        Path target = avatarDir.resolve(filename).normalize();
        return avatarDir.equals(target.getParent()) ? target : null;
    }

    private String detectExtension(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return ".jpg";
        }
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {
            return ".png";
        }
        if (bytes.length >= 6) {
            String header = new String(bytes, 0, 6, StandardCharsets.US_ASCII);
            if ("GIF87a".equals(header) || "GIF89a".equals(header)) {
                return ".gif";
            }
        }
        if (bytes.length >= 12) {
            String riff = new String(bytes, 0, 4, StandardCharsets.US_ASCII);
            String webp = new String(bytes, 8, 4, StandardCharsets.US_ASCII);
            if ("RIFF".equals(riff) && "WEBP".equals(webp)) {
                return ".webp";
            }
        }
        return null;
    }
}