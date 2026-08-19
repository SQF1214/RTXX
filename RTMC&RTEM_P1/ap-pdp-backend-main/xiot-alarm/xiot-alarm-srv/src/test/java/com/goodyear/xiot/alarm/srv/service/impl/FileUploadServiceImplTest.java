package com.goodyear.xiot.alarm.srv.service.impl;

import com.goodyear.xiot.base.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockitoAnnotations;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FileUploadServiceImplTest {

    private FileUploadServiceImpl fileUploadService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        fileUploadService = new FileUploadServiceImpl();
    }

    @Test
    void testConstructor() {
        assertNotNull(fileUploadService);
    }

    @Test
    void testUploadWithEmptyFile() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(true);

        assertThrows(BusinessException.class, () -> {
            fileUploadService.upload(file, "/test/path");
        });
    }

    @Test
    void testUploadWithInvalidExtension() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("test.exe");

        assertThrows(BusinessException.class, () -> {
            fileUploadService.upload(file, "/test/path");
        });
    }

    @Test
    void testUploadAudioFileWithEmptyFile() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(true);

        assertThrows(BusinessException.class, () -> {
            fileUploadService.uploadAudioFile(file, "/test/path");
        });
    }

    @Test
    void testUploadAudioFileWithInvalidExtension() throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("test.mp4");

        assertThrows(BusinessException.class, () -> {
            fileUploadService.uploadAudioFile(file, "/test/path");
        });
    }

    @Test
    void testViewFileWithInvalidPath() {
        ResponseEntity<Resource> response = fileUploadService.viewFile("../test.pdf", "/test/path");
        assertNotNull(response);
        assertEquals(400, response.getStatusCodeValue());
    }

    @Test
    void testViewAudioFileWithInvalidPath() {
        com.goodyear.xiot.alarm.srv.entity.AlarmAudioFile alarmAudioFile = 
            new com.goodyear.xiot.alarm.srv.entity.AlarmAudioFile();
        alarmAudioFile.setFileUrl("../test.mp3");
        
        ResponseEntity<Resource> response = fileUploadService.viewAudioFile(alarmAudioFile);
        assertNotNull(response);
        assertEquals(400, response.getStatusCodeValue());
    }
}