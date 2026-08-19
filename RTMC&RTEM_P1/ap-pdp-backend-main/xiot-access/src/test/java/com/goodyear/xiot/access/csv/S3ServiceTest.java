package com.goodyear.xiot.access.csv;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class S3ServiceTest {

    private S3Service s3Service;

    @Mock
    private S3Client s3Client;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        s3Service = new S3Service();
        
        // 使用反射设置私有字段
        try {
            java.lang.reflect.Field s3ClientField = S3Service.class.getDeclaredField("s3Client");
            s3ClientField.setAccessible(true);
            s3ClientField.set(s3Service, s3Client);
            
            java.lang.reflect.Field bucketNameField = S3Service.class.getDeclaredField("bucketName");
            bucketNameField.setAccessible(true);
            bucketNameField.set(s3Service, "test-bucket");
        } catch (Exception e) {
            fail("Failed to set up test: " + e.getMessage());
        }
    }

    @Test
    void testUploadFile() {
        String keyName = "test-file.txt";
        byte[] fileContent = "test content".getBytes();

        PutObjectResponse response = PutObjectResponse.builder().build();
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class))).thenReturn(response);

        String result = s3Service.uploadFile(keyName, fileContent);

        assertTrue(result.contains("成功"));
        verify(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void testUploadFileFromPath() throws IOException {
        String keyName = "test-file.txt";
        Path tempFile = Files.createTempFile("test", ".txt");
        Files.write(tempFile, "test content".getBytes());

        PutObjectResponse response = PutObjectResponse.builder().build();
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class))).thenReturn(response);

        String result = s3Service.uploadFileFromPath(keyName, tempFile);

        assertTrue(result.contains("成功"));
        verify(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
        
        // 清理临时文件
        Files.deleteIfExists(tempFile);
    }

    @Test
    void testDownloadFile() {
        String keyName = "test-file.txt";
        String content = "test content";
        InputStream inputStream = new ByteArrayInputStream(content.getBytes());

        ResponseInputStream<GetObjectResponse> responseInputStream = 
            new ResponseInputStream<>(GetObjectResponse.builder().build(), inputStream);

        when(s3Client.getObject(any(GetObjectRequest.class))).thenReturn(responseInputStream);

        InputStream result = s3Service.downloadFile(keyName);

        assertNotNull(result);
        verify(s3Client).getObject(any(GetObjectRequest.class));
    }

    @Test
    void testListObjects() {
        String prefix = "test/";

        // 创建模拟的 S3Object 列表
        S3Object s3Object1 = S3Object.builder().key("test/file1.txt").build();
        S3Object s3Object2 = S3Object.builder().key("test/file2.txt").build();

        ListObjectsV2Response response = ListObjectsV2Response.builder()
                .contents(s3Object1, s3Object2)
                .isTruncated(false)
                .build();

        when(s3Client.listObjectsV2(any(ListObjectsV2Request.class))).thenReturn(response);

        List<String> result = s3Service.listObjects(prefix);

        assertEquals(2, result.size());
        assertTrue(result.contains("test/file1.txt"));
        assertTrue(result.contains("test/file2.txt"));
        verify(s3Client).listObjectsV2(any(ListObjectsV2Request.class));
    }

    @Test
    void testListObjectsWithPagination() {
        String prefix = "test/";

        // 第一页响应
        S3Object s3Object1 = S3Object.builder().key("test/file1.txt").build();
        ListObjectsV2Response firstResponse = ListObjectsV2Response.builder()
                .contents(s3Object1)
                .isTruncated(true)
                .nextContinuationToken("token123")
                .build();

        // 第二页响应
        S3Object s3Object2 = S3Object.builder().key("test/file2.txt").build();
        ListObjectsV2Response secondResponse = ListObjectsV2Response.builder()
                .contents(s3Object2)
                .isTruncated(false)
                .build();

        when(s3Client.listObjectsV2(any(ListObjectsV2Request.class)))
                .thenReturn(firstResponse)
                .thenReturn(secondResponse);

        List<String> result = s3Service.listObjects(prefix);

        assertEquals(2, result.size());
        assertTrue(result.contains("test/file1.txt"));
        assertTrue(result.contains("test/file2.txt"));
        verify(s3Client, times(2)).listObjectsV2(any(ListObjectsV2Request.class));
    }

    @Test
    void testDeleteFile() {
        String keyName = "test-file.txt";

        DeleteObjectResponse response = DeleteObjectResponse.builder().build();
        when(s3Client.deleteObject(any(DeleteObjectRequest.class))).thenReturn(response);

        assertDoesNotThrow(() -> s3Service.deleteFile(keyName));
        verify(s3Client).deleteObject(any(DeleteObjectRequest.class));
    }

    @Test
    void testCopyFile() {
        String sourceKey = "source.txt";
        String destKey = "dest.txt";

        CopyObjectResponse response = CopyObjectResponse.builder().build();
        when(s3Client.copyObject(any(CopyObjectRequest.class))).thenReturn(response);

        assertDoesNotThrow(() -> s3Service.copyFile(sourceKey, destKey));
        verify(s3Client).copyObject(any(CopyObjectRequest.class));
    }

    @Test
    void testMoveFile() {
        String sourceKey = "source.txt";
        String destKey = "dest.txt";

        CopyObjectResponse copyResponse = CopyObjectResponse.builder().build();
        when(s3Client.copyObject(any(CopyObjectRequest.class))).thenReturn(copyResponse);
        
        DeleteObjectResponse deleteResponse = DeleteObjectResponse.builder().build();
        when(s3Client.deleteObject(any(DeleteObjectRequest.class))).thenReturn(deleteResponse);

        // 使用反射设置 useDelete 为 true
        try {
            java.lang.reflect.Field useDeleteField = S3Service.class.getDeclaredField("useDelete");
            useDeleteField.setAccessible(true);
            useDeleteField.set(s3Service, true);
        } catch (Exception e) {
            fail("Failed to set useDelete field: " + e.getMessage());
        }

        assertDoesNotThrow(() -> s3Service.moveFile(sourceKey, destKey));
        verify(s3Client).copyObject(any(CopyObjectRequest.class));
        verify(s3Client).deleteObject(any(DeleteObjectRequest.class));
    }
}