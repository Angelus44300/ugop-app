package org.ugop.app.infrastructure.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final long MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024;
    private final Path storageDirectory;

    public FileStorageService(
            @Value("${app.storage.registration-forms-directory:uploads/registration-forms}")
            String storageDirectory) {
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    public String storeRegistrationForm(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Le formulaire d'inscription ne peut pas être vide.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Le formulaire d'inscription ne doit pas dépasser 10 Mo.");
        }

        byte[] content = file.getBytes();
        FileType fileType = detectFileType(content);
        if (fileType == null) {
            throw new IllegalArgumentException("Le formulaire doit être un fichier PDF, PNG ou JPEG valide.");
        }
        validateDeclaredContentType(file.getContentType(), fileType.mediaType());

        Files.createDirectories(storageDirectory);
        String storedFileName = UUID.randomUUID() + fileType.extension();
        Path destination = storageDirectory.resolve(storedFileName).normalize();
        if (!destination.startsWith(storageDirectory)) {
            throw new IllegalArgumentException("Chemin de stockage invalide.");
        }

        try {
            Files.write(destination, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException exception) {
            try {
                Files.deleteIfExists(destination);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
        return storedFileName;
    }

    public void deleteRegistrationForm(String storedFileName) throws IOException {
        Path file = resolveStoredFile(storedFileName);
        Files.deleteIfExists(file);
    }

    public StoredRegistrationForm loadRegistrationForm(String storedFileName) throws IOException {
        Path file = resolveStoredFile(storedFileName);
        String extension = storedFileName.substring(storedFileName.lastIndexOf('.'));
        FileType fileType = switch (extension) {
            case ".pdf" -> new FileType(extension, MediaType.APPLICATION_PDF);
            case ".png" -> new FileType(extension, MediaType.IMAGE_PNG);
            case ".jpg" -> new FileType(extension, MediaType.IMAGE_JPEG);
            default -> throw new IllegalArgumentException("Type de formulaire invalide.");
        };
        return new StoredRegistrationForm(
                Files.readAllBytes(file),
                fileType.mediaType(),
                "registration-form" + extension
        );
    }

    private Path resolveStoredFile(String storedFileName) {
        if (!StringUtils.hasText(storedFileName)
                || !storedFileName.matches("[0-9a-fA-F-]{36}\\.(pdf|png|jpg)")) {
            throw new IllegalArgumentException("Chemin de formulaire invalide.");
        }
        Path file = storageDirectory.resolve(storedFileName).normalize();
        if (!file.startsWith(storageDirectory)) {
            throw new IllegalArgumentException("Chemin de formulaire invalide.");
        }
        return file;
    }

    private void validateDeclaredContentType(String declaredType, MediaType detectedType) {
        if (!StringUtils.hasText(declaredType)) {
            return;
        }
        MediaType declaredMediaType = MediaType.parseMediaType(declaredType);
        if (!declaredMediaType.isCompatibleWith(detectedType)) {
            throw new IllegalArgumentException("Le type MIME du formulaire ne correspond pas à son contenu.");
        }
    }

    private FileType detectFileType(byte[] content) {
        if (startsWith(content, new byte[]{'%', 'P', 'D', 'F', '-'})) {
            return new FileType(".pdf", MediaType.APPLICATION_PDF);
        }
        if (startsWith(content, new byte[]{
                (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A
        })) {
            return new FileType(".png", MediaType.IMAGE_PNG);
        }
        if (startsWith(content, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) {
            return new FileType(".jpg", MediaType.IMAGE_JPEG);
        }
        return null;
    }

    private boolean startsWith(byte[] content, byte[] signature) {
        if (content.length < signature.length) {
            return false;
        }
        for (int index = 0; index < signature.length; index++) {
            if (content[index] != signature[index]) {
                return false;
            }
        }
        return true;
    }

    private record FileType(String extension, MediaType mediaType) {}

    public record StoredRegistrationForm(byte[] content, MediaType mediaType, String filename) {}
}
