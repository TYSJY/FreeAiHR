package com.freehire.common.service;

import com.freehire.common.exception.BusinessException;
import com.freehire.common.storage.FileStorageProperties;
import com.freehire.common.storage.FileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileServiceTest {

    @Mock
    private FileStorageService fileStorageService;

    private FileStorageProperties properties;
    private FileService fileService;

    @BeforeEach
    void setUp() {
        properties = new FileStorageProperties();
        properties.getLocal().setAllowedTypes("pdf,doc,docx,jpg,jpeg,png,gif,xlsx,xls");
        properties.getLocal().setMaxFileSize(1);
        fileService = new FileService(fileStorageService, properties);
    }

    @Test
    void uploadFileAcceptsConfiguredTypeAndSafeFolder() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.pdf",
                "application/pdf",
                "content".getBytes());
        when(fileStorageService.upload(any(), eq("resume"))).thenReturn("resume/2026/05/resume.pdf");

        String path = fileService.uploadFile(file, "resume");

        assertThat(path).isEqualTo("resume/2026/05/resume.pdf");
        verify(fileStorageService).upload(file, "resume");
    }

    @ParameterizedTest
    @ValueSource(strings = {"resume", "avatar", "company", "public/company"})
    void uploadFileAcceptsKnownSafeFolders(String folder) {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "avatar.png",
                "image/png",
                "content".getBytes());
        when(fileStorageService.upload(any(), eq(folder))).thenReturn(folder + "/avatar.png");

        assertThat(fileService.uploadFile(file, folder)).isEqualTo(folder + "/avatar.png");
    }

    @Test
    void uploadFileRejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", new byte[0]);

        assertThatThrownBy(() -> fileService.uploadFile(file, "resume"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void uploadFileRejectsDisallowedExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "script.exe", "application/octet-stream", "x".getBytes());

        assertThatThrownBy(() -> fileService.uploadFile(file, "resume"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void uploadFileRejectsOversizedFile() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.pdf",
                "application/pdf",
                new byte[1024 * 1024 + 1]);

        assertThatThrownBy(() -> fileService.uploadFile(file, "resume"))
                .isInstanceOf(BusinessException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"../resume", "resume/../avatar", "/resume", "resume\\avatar", "resume.avatar", "resume//avatar"})
    void uploadFileRejectsUnsafeFolder(String folder) {
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", "x".getBytes());

        assertThatThrownBy(() -> fileService.uploadFile(file, folder))
                .isInstanceOf(BusinessException.class);
    }
}
