package com.goodyear.xiot.access.config;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.services.s3.S3Client;
import static org.junit.jupiter.api.Assertions.*;

class S3ConfigTest {

    @Test
    void testS3ClientWithRoleCredentials() {
        S3Config s3Config = new S3Config();
        
        // 设置测试值
        ReflectionTestUtils.setField(s3Config, "useRoleCredentials", true);
        ReflectionTestUtils.setField(s3Config, "roleArn", "test-role-arn");
        ReflectionTestUtils.setField(s3Config, "roleSessionName", "test-session-name");
        
        // 测试当使用角色凭证但缺少必要参数时抛出异常
        assertThrows(IllegalArgumentException.class, () -> {
            ReflectionTestUtils.setField(s3Config, "roleArn", "");
            s3Config.s3Client();
        });
        
        assertThrows(IllegalArgumentException.class, () -> {
            ReflectionTestUtils.setField(s3Config, "roleArn", "test-role-arn");
            ReflectionTestUtils.setField(s3Config, "roleSessionName", "");
            s3Config.s3Client();
        });
    }

    @Test
    void testS3ClientWithoutRoleCredentials() {
        S3Config s3Config = new S3Config();
        
        // 设置测试值
        ReflectionTestUtils.setField(s3Config, "useRoleCredentials", false);
        
        // 测试创建S3Client（注意：实际AWS连接不会建立，因为我们不进行集成测试）
        assertDoesNotThrow(() -> {
            S3Client s3Client = s3Config.s3Client();
            assertNotNull(s3Client);
        });
    }
}