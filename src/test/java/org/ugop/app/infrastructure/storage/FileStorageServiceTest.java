package org.ugop.app.infrastructure.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {

    @TempDir
    Path storageDirectory;

    @Test
    void storesLoadsAndDeletesAValidPdf() throws Exception {
        FileStorageService storageService = new FileStorageService(storageDirectory.toString());
        MockMultipartFile upload = new MockMultipartFile(
                "registrationForm",
                "registration.pdf",
                "application/pdf",
                "%PDF-1.7 form".getBytes(StandardCharsets.US_ASCII)
        );

        String storedFileName = storageService.storeRegistrationForm(upload);
        FileStorageService.StoredRegistrationForm loadedForm =
                storageService.loadRegistrationForm(storedFileName);

        assertThat(storedFileName).endsWith(".pdf");
        assertThat(loadedForm.filename()).isEqualTo("registration-form.pdf");
        assertThat(loadedForm.content()).isEqualTo(upload.getBytes());
        assertThat(Files.exists(storageDirectory.resolve(storedFileName))).isTrue();

        storageService.deleteRegistrationForm(storedFileName);
        assertThat(Files.exists(storageDirectory.resolve(storedFileName))).isFalse();
    }

    @Test
    void rejectsContentThatDoesNotMatchAnAllowedFileType() {
        FileStorageService storageService = new FileStorageService(storageDirectory.toString());
        MockMultipartFile upload = new MockMultipartFile(
                "registrationForm",
                "registration.pdf",
                "application/pdf",
                "not a pdf".getBytes(StandardCharsets.US_ASCII)
        );

        assertThatThrownBy(() -> storageService.storeRegistrationForm(upload))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsFilesOverTheConfiguredLimit() {
        FileStorageService storageService = new FileStorageService(storageDirectory.toString());
        MockMultipartFile upload = new MockMultipartFile(
                "registrationForm",
                "registration.pdf",
                "application/pdf",
                new byte[10 * 1024 * 1024 + 1]
        );

        assertThatThrownBy(() -> storageService.storeRegistrationForm(upload))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("10 Mo");
    }
}
