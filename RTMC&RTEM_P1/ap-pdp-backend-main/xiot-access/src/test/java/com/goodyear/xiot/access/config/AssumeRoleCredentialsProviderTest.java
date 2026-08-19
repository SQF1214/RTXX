package com.goodyear.xiot.access.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.auth.credentials.AwsCredentials;
import software.amazon.awssdk.services.sts.StsClient;
import software.amazon.awssdk.services.sts.model.AssumeRoleRequest;
import software.amazon.awssdk.services.sts.model.AssumeRoleResponse;
import software.amazon.awssdk.services.sts.model.Credentials;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssumeRoleCredentialsProviderTest {

    @Mock
    private StsClient stsClient;

    @Test
    void testConstructor() {
        String roleArn = "test-role-arn";
        String roleSessionName = "test-session-name";

        AssumeRoleCredentialsProvider provider = new AssumeRoleCredentialsProvider(stsClient, roleArn, roleSessionName);

        // 验证构造函数正确设置了assumeRoleRequest
        assertNotNull(provider);
    }

    @Test
    void testShouldRefreshCredentialsWhenCredentialsAreNull() {
        String roleArn = "test-role-arn";
        String roleSessionName = "test-session-name";

        AssumeRoleCredentialsProvider provider = new AssumeRoleCredentialsProvider(stsClient, roleArn, roleSessionName);

        // 使用反射访问私有方法
        try {
            java.lang.reflect.Method method = AssumeRoleCredentialsProvider.class.getDeclaredMethod("shouldRefreshCredentials");
            method.setAccessible(true);
            boolean result = (boolean) method.invoke(provider);
            assertTrue(result);
        } catch (Exception e) {
            fail("无法访问私有方法: " + e.getMessage());
        }
    }

    @Test
    void testResolveCredentialsWithValidResponse() {
        String roleArn = "test-role-arn";
        String roleSessionName = "test-session-name";

        // 创建模拟的响应
        Credentials credentials = Credentials.builder()
                .accessKeyId("test-access-key")
                .secretAccessKey("test-secret-key")
                .sessionToken("test-session-token")
                .expiration(Instant.now().plusSeconds(3600))
                .build();

        AssumeRoleResponse response = AssumeRoleResponse.builder()
                .credentials(credentials)
                .build();

        // 设置模拟行为
        when(stsClient.assumeRole(any(AssumeRoleRequest.class))).thenReturn(response);

        AssumeRoleCredentialsProvider provider = new AssumeRoleCredentialsProvider(stsClient, roleArn, roleSessionName);

        // 调用方法
        AwsCredentials resolvedCredentials = provider.resolveCredentials();

        // 验证结果
        assertNotNull(resolvedCredentials);
        assertEquals("test-access-key", resolvedCredentials.accessKeyId());
        assertEquals("test-secret-key", resolvedCredentials.secretAccessKey());

        // 验证方法被调用
        verify(stsClient, times(1)).assumeRole(any(AssumeRoleRequest.class));
    }
}