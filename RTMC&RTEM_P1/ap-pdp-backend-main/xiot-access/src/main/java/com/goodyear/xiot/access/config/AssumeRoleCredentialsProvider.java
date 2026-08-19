package com.goodyear.xiot.access.config; // 确保包名一致，或者根据实际情况调整

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.auth.credentials.AwsCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.services.sts.StsClient;
import software.amazon.awssdk.services.sts.model.AssumeRoleRequest;
import software.amazon.awssdk.services.sts.model.AssumeRoleResponse;

import java.time.Instant;

@Slf4j
public class AssumeRoleCredentialsProvider implements AwsCredentialsProvider {

    private final StsClient stsClient;
    private final AssumeRoleRequest assumeRoleRequest;

    private volatile AwsSessionCredentials currentCreds; // NOSONAR
    private volatile Instant expirationTime;

    // 提前刷新凭证的时间，单位：毫秒（这里设置为5分钟）
    private static final long REFRESH_BEFORE_EXPIRATION_MILLIS = 5 * 60 * 1000; // NOSONAR

    // 构造函数，接收 StsClient 和角色信息
    public AssumeRoleCredentialsProvider(StsClient stsClient, String roleArn, String roleSessionName) {
        this.stsClient = stsClient;
        this.assumeRoleRequest = AssumeRoleRequest.builder()
                .roleArn(roleArn)
                .roleSessionName(roleSessionName)
                //.durationSeconds(3600) // 1小时，可以根据需要调整
                .durationSeconds(3600) // 1小时，可以根据需要调整
                .build();
    }

    @Override
    public AwsCredentials resolveCredentials() {
        // 使用双重检查锁定来确保线程安全地刷新凭证
        if (shouldRefreshCredentials()) {
            synchronized (this) {
                if (shouldRefreshCredentials()) {
                    log.info("S3临时凭证已过期或即将过期，正在调用 assumeRole 刷新...");
                    try {
                        AssumeRoleResponse response = stsClient.assumeRole(assumeRoleRequest);

                        this.currentCreds = AwsSessionCredentials.create(
                                response.credentials().accessKeyId(),
                                response.credentials().secretAccessKey(),
                                response.credentials().sessionToken());

                        this.expirationTime = response.credentials().expiration();
                        log.info("S3临时凭证刷新成功，有效期至：{}", this.expirationTime);
                    } catch (Exception e) {
                        log.error("调用 assumeRole 刷新凭证失败: {}", e.getMessage(), e);
                        // 抛出异常，让上层调用者知道凭证获取失败
                        throw new RuntimeException("Failed to refresh AWS credentials", e);
                    }
                }
            }
        }
        return currentCreds;
    }

    private boolean shouldRefreshCredentials() {
        // 如果凭证是空的，或者当前时间已经晚于凭证过期时间减去提前刷新时间，则需要刷新
        return currentCreds == null || expirationTime == null ||
                Instant.now().isAfter(expirationTime.minusMillis(REFRESH_BEFORE_EXPIRATION_MILLIS));
    }
}