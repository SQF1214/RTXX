package com.goodyear.xiot.alarm.srv.service.impl;

import com.goodyear.xiot.alarm.srv.entity.AlarmAudioFile;
import com.goodyear.xiot.alarm.srv.service.FileUploadService;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Slf4j
@Service
public class FileUploadServiceImpl implements FileUploadService {

    private static final Set<String>
        ALLOWED_EXTENSIONS = new HashSet<>(Arrays.asList("pdf", "jpg", "jpeg", "png", "gif"));
    private static final Set<String>
            AUDIO_EXTENSIONS = new HashSet<>(Arrays.asList("mp3", "wav", "aac", "aiff", "cda","wma"));

    @Override
//    public Map<String,String> upload(MultipartFile file,String uploadPath,String baseAccessPath) {
    public Map<String, String> upload(MultipartFile file, String uploadPath) {
        // 1. 基础校验
        if (file.isEmpty()) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("上传的文件不能为空！"));
        }

        // 2. 文件类型校验 (当前只允许 pdf)
        String originalFilename = file.getOriginalFilename();
        String fileExtension = StringUtils.getFilenameExtension(originalFilename);
        if (fileExtension == null || !ALLOWED_EXTENSIONS.contains(fileExtension.toLowerCase())) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("文件类型错误，只允许上传PDF、JPG、PNG、GIF文件！"));
        }

        // 3. 生成新的唯一文件名和存储路径
        String uuid = UUID.randomUUID().toString().replace("-", "").replace(" ", "");
        String newFileName = uuid + "." + fileExtension;

        // 创建按日期分的子目录
//        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
//        Path relativePath = Paths.get(baseAccessPath, datePath, newFileName);
//        Path relativePath = Paths.get(baseAccessPath, newFileName);
        Path relativePath = Paths.get(newFileName);

        // 创建文件在服务器上的绝对存储路径
//        Path absolutePath = Paths.get(uploadPath, datePath);
        Path absolutePath = Paths.get(uploadPath);

        try {
            // 确保目录存在，不存在则创建
            Files.createDirectories(absolutePath);

            // 拼接完整的文件路径
            Path destinationFile = absolutePath.resolve(newFileName);

            // 4. 将文件从输入流复制到目标路径
            Files.copy(file.getInputStream(), destinationFile, StandardCopyOption.REPLACE_EXISTING); //NOSONAR

        } catch (IOException e) {
            log.error("文件传输失败，请检查磁盘空间和文件权限", e);
            throw new BusinessException(
                SystemErrorCodeEnum.SYS_ERR.setMsg("文件上传失败，请稍后重试！"));
        }

        // 5. 封装返回结果
        Map<String, String> responseVo = new HashMap<>();
        responseVo.put("originalFilename", originalFilename);
        responseVo.put("newFilename", newFileName);

        // 返回干净的、用于数据库存储的相对路径 (统一使用 / 分隔符)
//        responseVo.put("storagePath", relativePath.toString().replace("\\", "/").replace(baseAccessPath,""));
        responseVo.put("storagePath", relativePath.toString().replace("\\", "/"));
        responseVo.put("size", String.valueOf(file.getSize()));

        return responseVo;
    }

    @Override
    public ResponseEntity<Resource> viewFile(String filename, String uploadPath) {
        log.info("收到预览请求, 原始 filename: [{}]", filename);

        // 净化 filename，移除可能存在的前导斜杠**
        String sanitizedFilename = filename.startsWith("/") || filename.startsWith("\\")
            ? filename.substring(1)
            : filename;

        // 增加校验，防止路径遍历攻击
        if (!StringUtils.hasText(sanitizedFilename) || sanitizedFilename.contains("..")) {
            log.warn("请求的文件名无效或包含非法字符: {}", sanitizedFilename);
            return ResponseEntity.badRequest().build();
        }

        try {
            Path absolutePath = Paths.get(uploadPath,sanitizedFilename);
            log.info("成功拼接文件绝对路径: {}", absolutePath);
            Resource resource = new UrlResource(absolutePath.toUri()); //NOSONAR

            // 检查文件是否存在且可读
            if (resource.exists() && resource.isReadable()) {

                // 动态获取文件的媒体类型
                MediaType mediaType = getMediaTypeForFilename(filename);
                // 5. 设置响应头
                HttpHeaders headers = new HttpHeaders();
                headers.add(HttpHeaders.CONTENT_DISPOSITION,"inline; filename=\"" + resource.getFilename() + "\"");
                headers.setCacheControl(CacheControl.maxAge(7, TimeUnit.DAYS).cachePrivate());
                headers.setETag("W/\"" + Files.getLastModifiedTime(absolutePath).toMillis() + "\"");

                // 返回文件内容
                return ResponseEntity.ok()
                    .headers(headers)
                    .contentType(mediaType)
                    .body(resource);
            } else {
                // 文件不存在或不可读，可以记录日志并返回 404
                log.warn("请求的文件不存在或无法读取: {}", absolutePath);
                return ResponseEntity.notFound().build();
            }
        } catch (MalformedURLException e) {
            log.error("构建文件路径时出错", e);
            return ResponseEntity.badRequest().build();
        } catch (IOException e) {
            log.error("读取文件流失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }



    @Override
    public Map<String, String> uploadAudioFile(MultipartFile file, String uploadPath) {
        // 1. 基础校验
        if (file.isEmpty()) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("上传的文件不能为空！"));
        }
        // 2. 文件类型校验 (当前只允许 pdf)
        String audioFilename = file.getOriginalFilename();
        String fileExtension = StringUtils.getFilenameExtension(audioFilename);
        if (fileExtension == null || !AUDIO_EXTENSIONS.contains(fileExtension.toLowerCase())) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("文件类型错误，只允许上传mp3、wav、aac、aiff、cda、wma文件！"));
        }

        // 3. 生成新的唯一文件名和存储路径
        String uuid = UUID.randomUUID().toString().replace("-", "").replace(" ", "");
        String newFileName = uuid + "." + fileExtension;

        // 创建按日期分的子目录
//        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
//        Path relativePath = Paths.get(baseAccessPath, datePath, newFileName);
//        Path relativePath = Paths.get(baseAccessPath, newFileName);
        Path relativePath = Paths.get(newFileName);

        // 创建文件在服务器上的绝对存储路径
//        Path absolutePath = Paths.get(uploadPath, datePath);
        Path absolutePath = Paths.get(uploadPath);
        try {
            // 确保目录存在，不存在则创建
            Files.createDirectories(absolutePath);
            // 拼接完整的文件路径
            Path destinationFile = absolutePath.resolve(newFileName);
            // 4. 将文件从输入流复制到目标路径
            Files.copy(file.getInputStream(), destinationFile, StandardCopyOption.REPLACE_EXISTING); //NOSONAR
        } catch (IOException e) {
            log.error("文件传输失败，请检查磁盘空间和文件权限", e);
            throw new BusinessException(
                    SystemErrorCodeEnum.SYS_ERR.setMsg("文件上传失败，请稍后重试！"));
        }
        // 5. 封装返回结果
        Map<String, String> responseVo = new HashMap<>();
        responseVo.put("audioFilename", audioFilename);
        responseVo.put("newFileName", newFileName);
        // 返回干净的、用于数据库存储的相对路径 (统一使用 / 分隔符)
//        responseVo.put("storagePath", relativePath.toString().replace("\\", "/").replace(baseAccessPath,""));
        responseVo.put("storagePath", absolutePath.toString().replace("\\", "/")+"/"+relativePath.toString());
        responseVo.put("size", String.valueOf(file.getSize()));

        return responseVo;
    }

    @Override
    public ResponseEntity<Resource> viewAudioFile(AlarmAudioFile alarmAudioFile) {
        log.info("收到预览请求, 原始 fileUrl: [{}]", alarmAudioFile.getFileUrl());
        // 增加校验，防止路径遍历攻击
        if (!StringUtils.hasText(alarmAudioFile.getFileUrl()) || alarmAudioFile.getFileUrl().contains("..")) {
            log.warn("请求的文件名无效或包含非法字符: {}", alarmAudioFile.getFileUrl());
            return ResponseEntity.badRequest().build();
        }
        try {
            Path absolutePath = Paths.get(alarmAudioFile.getFileUrl());
            log.info("成功拼接文件绝对路径: {}", absolutePath);
            Resource resource = new UrlResource(absolutePath.toUri());
            // 检查文件是否存在且可读
            if (resource.exists() && resource.isReadable()) {
                // 动态获取文件的媒体类型
                MediaType mediaType = getMediaTypeForFilename(alarmAudioFile.getFileName());
                // 5. 设置响应头
                HttpHeaders headers = new HttpHeaders();
                headers.add(HttpHeaders.CONTENT_DISPOSITION,"inline; filename=\"" + resource.getFilename() + "\"");
                headers.setCacheControl(CacheControl.maxAge(7, TimeUnit.DAYS).cachePrivate());
                headers.setETag("W/\"" + Files.getLastModifiedTime(absolutePath).toMillis() + "\"");

                // 返回文件内容
                return ResponseEntity.ok()
                        .headers(headers)
                        .contentType(mediaType)
                        .body(resource);
            } else {
                // 文件不存在或不可读，可以记录日志并返回 404
                log.warn("请求的文件不存在或无法读取: {}", absolutePath);
                throw new BusinessException(
                        SystemErrorCodeEnum.SYS_ERR.setMsg("文件不存在，请重新上传"));
            }
        } catch (MalformedURLException e) {
            log.error("构建文件路径时出错", e);
            return ResponseEntity.badRequest().build();
        } catch (IOException e) {
            log.error("读取文件流失败", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 根据文件名动态获取媒体类型 (Content-Type)
     *
     * @param filename 文件名
     * @return MediaType
     */
    private MediaType getMediaTypeForFilename(String filename) {
        // 从文件名中提取扩展名
        String extension = StringUtils.getFilenameExtension(filename);
        if (extension == null) {
            // 没有扩展名，作为通用二进制流处理 (触发下载)
            return MediaType.APPLICATION_OCTET_STREAM;
        }

        // 根据扩展名返回对应的 MediaType
        switch (extension.toLowerCase()) {
            case "pdf":
                return MediaType.APPLICATION_PDF;
            case "jpg":
            case "jpeg":
                return MediaType.IMAGE_JPEG;
            case "png":
                return MediaType.IMAGE_PNG;
            case "gif":
                return MediaType.IMAGE_GIF;
            case "mp3":
                return MediaType.parseMediaType("audio/mpeg");
            case "wav":
                return MediaType.parseMediaType("audio/wav");
            case "aac":
                return MediaType.parseMediaType("audio/aac");
            case "aiff":
                return MediaType.parseMediaType("audio/aiff");
            case "wma":
                return MediaType.parseMediaType("audio/x-ms-wma");
            default:
                // 对于未知的扩展名，作为通用二进制流处理 (触发下载)
                return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

}