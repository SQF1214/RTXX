package com.goodyear.xiot.alarm.srv.service;

import java.util.Map;

import com.goodyear.xiot.alarm.srv.entity.AlarmAudioFile;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

public interface FileUploadService {
    /**
     * 上传单个文件
     *
     * @param file Spring MVC 的文件对象
     * @return 包含文件信息的VO
     */
//    Map<String,String> upload(MultipartFile file, String uploadPath,String baseAccessPath);
    Map<String,String> upload(MultipartFile file, String uploadPath);

    ResponseEntity<Resource> viewFile(String filename,String uploadPath);

    Map<String,String> uploadAudioFile(MultipartFile file, String uploadPath);

    ResponseEntity<Resource> viewAudioFile(AlarmAudioFile alarmAudioFile);

}