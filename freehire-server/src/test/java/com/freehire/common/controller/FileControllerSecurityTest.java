package com.freehire.common.controller;

import com.freehire.common.config.SaTokenConfig;
import com.freehire.common.exception.GlobalExceptionHandler;
import com.freehire.common.service.FileService;
import com.freehire.common.storage.FileStorageService;
import com.freehire.modules.careers.controller.CareersController;
import com.freehire.modules.careers.service.CareersService;
import cn.dev33.satoken.spring.SaBeanInject;
import cn.dev33.satoken.spring.SaBeanRegister;
import cn.dev33.satoken.spring.SaTokenContextRegister;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {FileController.class, CareersController.class})
@Import({SaTokenConfig.class, GlobalExceptionHandler.class})
@ImportAutoConfiguration({SaTokenContextRegister.class, SaBeanRegister.class, SaBeanInject.class})
class FileControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FileService fileService;

    @MockBean
    private FileStorageService fileStorageService;

    @MockBean
    private CareersService careersService;

    @Test
    void filesUploadRequiresLogin() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", "content".getBytes());

        mockMvc.perform(multipart("/files/upload").file(file))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void filesDownloadRequiresLogin() throws Exception {
        mockMvc.perform(get("/files/download").param("path", "resume/2026/05/resume.pdf"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void filesDeleteRequiresLogin() throws Exception {
        mockMvc.perform(delete("/files").param("path", "resume/2026/05/resume.pdf"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void publicResumeUploadRemainsAnonymous() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", "content".getBytes());
        when(fileService.uploadFile(any(), eq("resume"))).thenReturn("resume/2026/05/resume.pdf");

        mockMvc.perform(multipart("/public/upload-resume").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.path").value("resume/2026/05/resume.pdf"));
    }
}
