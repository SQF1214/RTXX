package com.goodyear.xiot.access.csv;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList; // 导入 ArrayList
import java.util.List;
import java.util.stream.Collectors;

// 引入日志，方便调试
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j // 添加 Lombok 的日志注解
public class S3Service {

    @Autowired // NOSONAR
    private S3Client s3Client;
    @Value("${gty.aws.s3.useDelete}")
    private boolean useDelete;
    @Value("${gty.aws.s3.bucketName}")
    private String bucketName;
// = "gydi-prd-dl-plant-smartfactory-us-east-1-383520622580"; // 在 application.properties 中配置你的 S3 存储桶名称
    //private String bucketName = "aws-glue-assets-467410558629-us-east-1"; // 在 application.properties 中配置你的 S3 存储桶名称

    /**
     * 上传文件到 S3 存储桶。
     *
     * @param keyName S3 对象的键名（包括路径，例如 "folder/filename.txt"）
     * @param fileContent 文件的字节数组内容
     * @return 上传成功消息
     */
    public String uploadFile(String keyName, byte[] fileContent) {
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(keyName)
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromBytes(fileContent));
        log.info("文件上传成功: {}", keyName);
        return "文件上传成功: " + keyName;
    }

    /**
     * 从本地文件路径上传文件到 S3 存储桶。
     *
     * @param keyName S3 对象的键名
     * @param filePath 本地文件的路径
     * @return 上传成功消息
     * @throws IOException 如果文件读取失败
     */
    public String uploadFileFromPath(String keyName, Path filePath) throws IOException {
        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(keyName)
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromFile(filePath));
        log.info("文件从路径上传成功: {}", keyName);
        return "文件从路径上传成功: " + keyName;
    }

    /**
     * 从 S3 下载文件并返回其输入流。
     *
     * @param keyName S3 对象的键名
     * @return 文件的输入流
     */
    public InputStream downloadFile(String keyName) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(keyName)
                .build();

        ResponseInputStream<GetObjectResponse> s3Object = s3Client.getObject(getObjectRequest);
        return s3Object;
    }

    /**
     * 从 S3 下载文件并保存到指定的本地路径。
     *
     * @param keyName S3 对象的键名
     * @param destinationPath 本地保存文件的目标路径
     * @throws IOException 如果文件写入失败
     */
    public void downloadFileToPath(String keyName, Path destinationPath) throws IOException {
        try (InputStream is = downloadFile(keyName)) {
            Files.copy(is, destinationPath, StandardCopyOption.REPLACE_EXISTING);
            log.info("文件 '{}' 已下载到 '{}'", keyName, destinationPath.toAbsolutePath());
        } catch (IOException e) {
            log.error("下载文件 '{}' 到 '{}' 失败: {}", keyName, destinationPath.toAbsolutePath(), e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 列出存储桶中指定前缀下的所有对象。
     * S3 的“文件夹”概念实际上是对象键的前缀。
     *
     * 【核心修改】此方法已更新以处理 S3 的分页结果，确保获取所有对象。
     *
     * @param prefix S3 对象键的前缀 (例如 "my-folder/" 或 "data/csv/")
     * @return 符合前缀的所有对象键的列表
     */
    public List<String> listObjects(String prefix) {
        List<String> allObjectKeys = new ArrayList<>();
        String continuationToken = null; // 用于分页的令牌

        do {
            ListObjectsV2Request.Builder requestBuilder = ListObjectsV2Request.builder()
                    .bucket(bucketName)
                    .prefix(prefix) // 添加前缀过滤
                    .maxKeys(1000); // 明确设置最大返回数量，虽然通常是默认值

            if (continuationToken != null) {
                requestBuilder.continuationToken(continuationToken); // 设置分页令牌
            }

            ListObjectsV2Request listObjectsV2Request = requestBuilder.build();

            ListObjectsV2Response listObjectsV2Response = s3Client.listObjectsV2(listObjectsV2Request);

            // 将当前页的对象键添加到总列表中
            listObjectsV2Response.contents().stream()
                    .map(S3Object::key)
                    .forEach(allObjectKeys::add);

            // 检查是否还有下一页
            if (listObjectsV2Response.isTruncated()) {
                continuationToken = listObjectsV2Response.nextContinuationToken();
                log.debug("S3 listObjects 分页中，当前已获取 {} 个对象，继续获取下一页...", allObjectKeys.size());
            } else {
                continuationToken = null; // 没有更多页了
            }

        } while (continuationToken != null); // 当 continuationToken 不为 null 时继续循环

        log.info("S3 listObjects 完成，前缀 '{}' 下共获取到 {} 个对象。", prefix, allObjectKeys.size());
        return allObjectKeys;
    }
    /**
     * 从 S3 存储桶中删除指定的文件。
     *
     * @param keyName S3 对象的键名
     */
    public void deleteFile(String keyName) {
        try {
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(keyName)
                    .build();
            s3Client.deleteObject(deleteObjectRequest);
           // log.info("文件删除成功: {}", keyName);
        } catch (S3Exception e) {
            log.error("删除文件 '{}' 失败: {}", keyName, e.getMessage());
            throw e;
        }
    }

    /**
     * 将文件从一个 S3 位置复制到另一个位置。
     *
     * @param sourceKeyName 源文件的键名
     * @param destinationKeyName 目标文件的键名
     */
    public void copyFile(String sourceKeyName, String destinationKeyName) {
        try {
            CopyObjectRequest copyObjectRequest = CopyObjectRequest.builder()
                    .sourceBucket(bucketName)
                    .sourceKey(sourceKeyName)
                    .destinationBucket(bucketName)
                    .destinationKey(destinationKeyName)
                    .build();
            s3Client.copyObject(copyObjectRequest);
            log.info("文件 '{}' 已成功复制到 '{}'", sourceKeyName, destinationKeyName);
        } catch (S3Exception e) {
            log.error("复制文件 '{}' 到 '{}' 失败: {}", sourceKeyName, destinationKeyName, e.getMessage());
            throw e;
        }
    }

    /**
     * 将文件从一个 S3 位置移动（复制并删除）到另一个位置。
     *
     * @param sourceKeyName 源文件的键名
     * @param destinationKeyName 目标文件的键名
     */
    public void moveFile(String sourceKeyName, String destinationKeyName) {
        try {
            // 1. 复制文件到目标位置
            if (useDelete) {
                copyFile(sourceKeyName, destinationKeyName);
                // 2. 删除源文件
                deleteFile(sourceKeyName);
                log.info("文件 '{}' 已成功移动(删除)到 '{}'", sourceKeyName, destinationKeyName);
            }
        } catch (Exception e) {
            log.error("移动文件 '{}' 到 '{}' 失败，源文件可能未被删除。", sourceKeyName, destinationKeyName, e);
            throw e;
        }
    }
}