package com.goodyear.xiot.system.srv.web.frontend.base.utils;

import com.goodyear.xiot.system.srv.config.XiotSystemRedisManager;
import com.goodyear.xiot.base.utils.FTPUtils;
import com.goodyear.xiot.base.utils.XiotFtpUtil;
import com.goodyear.xiot.system.srv.config.XiotSystemRedisManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;


/**
 * @program: xiot_platform
 * @description:
 * @author: hcy
 * @create: 2020-11-18 17:05
 */
@Component
@Slf4j
public class XiotSystemFileUtil {
//    @Value("${ftpurl}")
//    private  String ftpurl;
//    @Value("${ftpUser}")
//    private  String ftpUser;
//    @Value("${ftpPasswd}")
//    private  String ftpPasswd;
//    @Value("${ftpport}")
//    private  int ftpport;

    private  String ftpurl;
    private  String ftpUser;
    private  String ftpPasswd;
    private  int ftpport;

    public  enum FileType{
        ICON,
        DEVICE,
        MONITOR,
        TMP
    }

    public String getFileNameByCurrentTime(String suffix){
        String str=String.valueOf(System.currentTimeMillis());
        return str+suffix;
    }

    public String getLocaldir() {
        return localdir;
    }


    private String localdir = System.getProperty("user.home")
            + File.separator+"xiottmpfiles"+File.separator; //  unix ->  /root/xiottmpfiles/   win -> C:\${user}\xiottmpfiles


    private XiotFtpUtil fileUtil;
    @Autowired // NOSONAR
    private XiotSystemRedisManager redisUtil;
    @PostConstruct
    private void initFileUtil(){
        fileUtil=new XiotFtpUtil(ftpurl,ftpUser,ftpPasswd,ftpport);

        File dir=new File(localdir);
        if (dir.exists()==false){
            dir.mkdirs();
        }
        //创建了还不存在的话。就说明权限不足。直接抛错。因为本地文件不能用上传功能=废的
        if (dir.exists()==false){
            System.exit(255);
        }

    }

    /**
     * 获取图片文件
     * @param iconName
     * @return 图片文件地址。
     */
    public String getIcon(String iconName){
        return getFile(iconName, FileType.ICON);
    }

    /**
     * 保存图片
     * @param iconFilePath  本地路径
     * @return
     */
    public String setIcon(String iconFilePath){
      return setFile(iconFilePath, FileType.ICON);
    }

    /**
     * 获取设备相关文件
     * @param filePath
     * @return
     */
    public String getDeviceFile(String filePath){
        return getFile(filePath, FileType.DEVICE);
    }


    public boolean deleteFile(String ftpDir) throws IOException {
        return FTPUtils.deleteFile(ftpDir, ftpurl, ftpport, ftpUser, ftpPasswd);
    }

    /**
     * 设置设备相关文件
     * @param filePath  本地路径
     * @return
     */
    public String setDeviceFile(String filePath){
        return setFile(filePath, FileType.DEVICE);
    }

    /**
     * 创建一个设备文件并且上传
     * @param fileName
     * @return 本地路径
     */
    public String createDeviceFile(String fileName) {

        File file=new File(localdir+fileName);
        if (file.exists()){
            file.delete(); // NOSONAR
        }
        if (file.exists()==false){
            try {
                file.createNewFile(); // NOSONAR
            } catch (IOException e) {
                log.error(e.toString());
                
            }
        }
        String filePath=file.getAbsolutePath();

        return filePath;
    }

    /**
     * 创建一个日志文件并且上传
     * @param fileName
     * @return 本地路径
     */
    public String createLogFile(String fileName) {

        File file=new File(localdir+fileName);
        if (file.exists()==false){
            try {
                file.createNewFile(); // NOSONAR
            } catch (IOException e) {
                log.error(e.toString());
                
            }
        }
        String filePath=file.getAbsolutePath();

        return filePath;
    }

    /**
     * 设置监控相关文件
     * @param filePath
     */
    public String setMonitor(String filePath) {
        return setFile(filePath, FileType.MONITOR);
    }

    public String getMonitor(String filePath){
        return getFile(filePath, FileType.MONITOR);
    }


    /**
     * 存临时文件
     * @param filePath
     * @return
     */
    public String setTmpFile(String filePath){
        return setFile(filePath, FileType.TMP);
    }

    /**
     * 获取临时文件
     * @param filePath
     * @return
     */
    public String getTmpFile(String filePath){
        return getFile(filePath, FileType.TMP);
    }


    private String getFile(String ftpFilePath,FileType type){
        String localPath=getLocalPath(StringUtil.getFileName(ftpFilePath),type);
        log.info("获取ftp文件："+ftpFilePath+" ,本地路径:"+localPath);
        String path=readCache(ftpFilePath);
        log.info("缓存路径为:"+path);
        //返回缓存
        if (new File(path).exists()){
            log.info("返回缓存");
            return path;
        }else {
            localPath= fileUtil.getFile(ftpFilePath, localPath);
            if (localPath!=null){
                cache(ftpFilePath,localPath);
                return localPath;
            }else {
                log.error("ftp上找不到这个文件:"+ftpFilePath);
                //不喜欢会null导致外面要try catch。就这样。
                return "";
            }

        }
    }

    private String readCache(String ftpFilePath) {
        log.debug("读取文件缓存:"+ftpFilePath);
        byte[] bytes=redisUtil.get(getCacheKey(ftpFilePath));
        if (bytes==null){
            return "";
        }
        return new String(bytes);
    }
    private void  cache(String ftpPath,String localPath){
        log.debug("缓存:"+ftpPath+",value:"+localPath);
        redisUtil.set(getCacheKey(ftpPath),localPath.getBytes(),60*20);//20分钟


    }

    private byte[] getCacheKey(String ftpFilePath){
        return ("xiot-adminFile:"+ftpFilePath).getBytes();
    }

    private String setFile(String filePath, FileType type) {
        String ftpPath = fileUtil.setFile(filePath, getSubDirForType(type));
        cache(ftpPath, filePath);
        return ftpPath;
    }


    /**
     *  获取本地文件
     * @param fileName
     * @param type
     * @return
     */
    private String getLocalPath(String fileName, FileType type) {
        return StringUtil.appendPathCompent(localdir,getSubDirForType(type)) +fileName;

    }


    private String getSubDirForType(FileType type){
        switch (type){
            case ICON:
                return "/icon/";
            case DEVICE:
                return "/device/";
            case MONITOR:
                return "/monitor/";
            case TMP:
                return "/tmp/";
            default:
                return "";
        }
    }

}
