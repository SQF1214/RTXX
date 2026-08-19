package com.goodyear.xiot.access.config;// S3Config.java

import org.springframework.beans.factory.annotation.Value;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.regions.providers.DefaultAwsRegionProviderChain;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.sts.StsClient;

@Configuration
public class S3Config {
//    @Value("${cloud.aws.region.static:#{null}}") // 允许为空，让 DefaultAwsRegionProviderChain 决定
//    private String awsRegion;
//
//    // 从 application.properties 中读取 IAM Role ARN
//    @Value("${cloud.aws.s3.roleArn}")
//    private String roleArn;
//
//    // 从 application.properties 中读取会话名称
//    @Value("${cloud.aws.s3.roleSessionName}")
//    private String roleSessionName;
//    @Bean
//    public S3Client s3Client() {
//        Region region = new DefaultAwsRegionProviderChain().getRegion();
//        return S3Client.builder()
//                .region(region)
//                .build();
//    }

    // 从 application.properties 中读取 AWS 区域
    // 如果没有明确配置，DefaultAwsRegionProviderChain 会尝试从环境变量、EC2 实例元数据等获取
//    @Value("${cloud.aws.region.static:#{null}}") // 允许为空，让 DefaultAwsRegionProviderChain 决定
    private String awsRegion = "us-east-1";
    @Value("${gty.aws.s3.useRoleCredentials}")
    private boolean useRoleCredentials;
    //
//    // 从 application.properties 中读取 IAM Role ARN
//    @Value("${cloud.aws.s3.roleArn}")
//    private String roleArn;
//
//    // 从 application.properties 中读取会话名称
//    @Value("${cloud.aws.s3.roleSessionName}")
//    private String roleSessionName;
    @Value("${gty.aws.s3.roleArn}")
    private  String roleArn;
    @Value("${gty.aws.s3.roleSessionName}")
    private  String roleSessionName;
//    @Value("${gty.aws.s3.roleArn}")
//    private  String roleArn;
//    @Value("${gty.aws.s3.roleSessionName}")
//    private  String roleSessionName;
//    private static String roleArn = "arn:aws:iam::417518835493:role/gy-ap-pdp-s3-sfactory-role";
//    private static String roleSessionName = "gy-ap-pdp-s3-sfactory-role-session";

    //    @Bean
//    public StsClient stsClient() {
//        Region region;
//        if (awsRegion != null && !awsRegion.isEmpty()) {
//            region = Region.of(awsRegion);
//        } else {
//            region = new DefaultAwsRegionProviderChain().getRegion();
//        }
//        return StsClient.builder()
//                .region(region)
//                .credentialsProvider(DefaultCredentialsProvider.create())
//                .build();
//    }
//
//    @Bean
//    public S3Client s3Client(StsClient stsClient) {
//        Region region;
//        if (awsRegion != null && !awsRegion.isEmpty()) {
//            region = Region.of(awsRegion);
//        } else {
//            region = new DefaultAwsRegionProviderChain().getRegion();
//        }
//        AssumeRoleCredentialsProvider assumeRoleCredentialsProvider =
//                new AssumeRoleCredentialsProvider(stsClient, roleArn, roleSessionName);
//
//        return S3Client.builder()
//                .region(region)
//                .credentialsProvider(assumeRoleCredentialsProvider)
//                .build();
//    }
    @Bean
    public S3Client s3Client() {
        // 优先使用配置文件中的区域，如果未配置，则使用 DefaultAwsRegionProviderChain
        Region region;
        if (awsRegion != null && !awsRegion.isEmpty()) {
            region = Region.of(awsRegion);
        } else {
            region = new DefaultAwsRegionProviderChain().getRegion();
        }

        // 根据 useRoleCredentials 配置，区分生产和开发环境
        if (useRoleCredentials) {
            // 生产环境：使用 STS 服务和 IAM 角色来获取临时凭证
            if (roleArn.isEmpty() || roleSessionName.isEmpty()) {
                throw new IllegalArgumentException("IAM Role ARN or Role Session Name is not configured for production environment.");
            }

            // 创建 StsClient
            StsClient stsClient = StsClient.builder()
                    .region(region)
                    .credentialsProvider(DefaultCredentialsProvider.create())
                    .build();
            AssumeRoleCredentialsProvider assumeRoleCredentialsProvider =
                new AssumeRoleCredentialsProvider(stsClient, roleArn, roleSessionName);

            return S3Client.builder()
                    .region(region)
                    .credentialsProvider(assumeRoleCredentialsProvider)
                    .build();
        } else {
            // 开发环境：使用默认凭证提供者链
            // 凭证将从环境变量、配置文件、EC2实例元数据等来源自动获取
            return S3Client.builder()
                    .region(region)
                    .credentialsProvider(DefaultCredentialsProvider.create())
                    .build();
        }
    }
}