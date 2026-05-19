package com.freehire.common.storage.impl;

import com.freehire.common.exception.BusinessException;
import com.freehire.common.storage.FileStorageProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileStorageServiceTest {

    @TempDir
    Path tempDir;

    private LocalFileStorageService storageService;

    @BeforeEach
    void setUp() {
        FileStorageProperties.LocalConfig config = new FileStorageProperties.LocalConfig();
        config.setBasePath(tempDir.toString());
        config.setUrlPrefix("/api/files");
        storageService = new LocalFileStorageService(config);
    }

    @Test
    void uploadAndDownloadFileWithinBasePath() throws Exception {
        byte[] content = "resume-content".getBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.pdf",
                "application/pdf",
                content);

        String path = storageService.upload(file, "resume");

        assertThat(path).startsWith("resume/");
        assertThat(storageService.getFullPath(path)).startsWith(tempDir.toAbsolutePath().normalize());
        try (InputStream inputStream = storageService.download(path)) {
            assertThat(inputStream.readAllBytes()).isEqualTo(content);
        }
    }

    @Test
    void uploadFromInputStreamStoresFileWithinBasePath() throws Exception {
        String path = storageService.upload(
                new ByteArrayInputStream("avatar-content".getBytes()),
                "avatar",
                "avatar.png",
                "image/png");

        assertThat(path).startsWith("avatar/");
        assertThat(storageService.exists(path)).isTrue();
    }

    @ParameterizedTest
    @MethodSource("invalidPaths")
    void downloadRejectsUnsafePath(String path) {
        assertThatThrownBy(() -> storageService.download(path))
                .isInstanceOf(BusinessException.class);
    }

    @ParameterizedTest
    @MethodSource("invalidPaths")
    void existsRejectsUnsafePath(String path) {
        assertThatThrownBy(() -> storageService.exists(path))
                .isInstanceOf(BusinessException.class);
    }

    @ParameterizedTest
    @MethodSource("invalidPaths")
    void deleteRejectsUnsafePath(String path) {
        assertThatThrownBy(() -> storageService.delete(path))
                .isInstanceOf(BusinessException.class);
    }

    private static Stream<String> invalidPaths() {
        return Stream.of(
                "",
                " ",
                "../application-dev.yml",
                "resume/../../application-dev.yml",
                "resume\\2026\\05\\resume.pdf",
                Path.of(System.getProperty("java.io.tmpdir"), "outside.pdf").toString());
    }
}
