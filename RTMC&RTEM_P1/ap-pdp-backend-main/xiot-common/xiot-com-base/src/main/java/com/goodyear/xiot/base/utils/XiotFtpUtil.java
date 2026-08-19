package com.goodyear.xiot.base.utils;

import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.UnsupportedEncodingException;

/**
 * @program: xiot_platform
 * @description: ftp文件
 * @author: hcy
 * @create: 2020-11-18 14:59
 */

@Slf4j
public class XiotFtpUtil {

    private  String ftpurl;


    private  String ftpUser;

    private  String ftpPasswd;

    private  int ftpport;

    public XiotFtpUtil(String ftpUrl,  String ftpUser, String ftpPasswd, Integer ftpPort){
        this.ftpurl=ftpUrl;
        this.ftpUser=ftpUser;
        this.ftpPasswd=ftpPasswd;
        this.ftpport=ftpPort;
    }

    /**
     * 最单纯的获取文件
     * @param ftpfilePath  ftp文件路径.需要全路径
     * @param localPath    本地文件路径
     * @return 图片文件地址。
     */
    public String getFile(String ftpfilePath,String localPath){
        String ftpDir=StringUtil.getDir(ftpfilePath);
        String ftpFileName= StringUtil.getFileName(ftpfilePath);
        boolean result=FTPUtils.downloadFile(ftpDir,ftpFileName,localPath, ftpurl, ftpport,ftpUser,ftpPasswd);
        if (result){
            return localPath;
        }else {
            return null;
        }
    }

    /**
     * 最单纯的存文件方法
     * @param localPath 本地文件
     * @param ftpDir ftp路径.不需要全路径
     * @return
     */
    public String setFile(String localPath, String ftpDir) {
        String ftpFileName, resultFileName;
        File localFile = new File(localPath);
        String localFileName = localFile.getName();
        try {
            ftpFileName = new String(localFileName.getBytes(), "iso-8859-1");//统一命名ftp协议名称
            resultFileName = localFileName;//转换成功得话。虽然这边debug是乱码。但是服务器上是中文的了。
        } catch (UnsupportedEncodingException e) {
            log.error("ftp上传文件转换名称失败,使用系统时间做文件名:" + e.getLocalizedMessage());
            ftpFileName = String.valueOf(System.currentTimeMillis());
            resultFileName = ftpFileName;
        }

        boolean result = FTPUtils.uploadToFTP(ftpDir, ftpFileName, localFile.getPath(), ftpurl, ftpport, ftpUser, ftpPasswd, "02");
        if (result) {
            return ftpDir + resultFileName;
        } else {
            return null;
        }
    }



}