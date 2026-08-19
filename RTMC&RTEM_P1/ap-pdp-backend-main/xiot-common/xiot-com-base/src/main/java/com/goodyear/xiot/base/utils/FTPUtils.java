package com.goodyear.xiot.base.utils;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.net.PrintCommandListener;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPReply;

import java.io.*;
import java.net.SocketException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Created by xiaoyang on 2016/1/19.
 */
@Slf4j
public class FTPUtils {

    private static byte[] bytes = new byte[0];

    /**
     * 获取FTPClient对象
     *
     * @return ftpClient FTP客户端对象
     */
    private static FTPClient getFTPClient(String ip, int port, String userName, String password, String FTPMode) {
        FTPClient ftpClient = null;

        log.info("开始连接FTP服务器！");

        try {
            ftpClient = new FTPClient();// NOSONAR

            //当日志为debug时，输出FTP指令
            ftpClient.addProtocolCommandListener(new PrintCommandListener(new PrintWriter(new OutputStream() {
                @Override
                public void write(int b) throws IOException {
                    log.debug("FTP指令：" + (char) b);
                }

                @Override
                public void write(byte[] b, int off, int len) throws IOException {
                    log.debug("FTP指令：" + new String(b, off, len));
                }

                @Override
                public void write(byte[] b) throws IOException {
                    write(b, 0, b.length);
                }
            }), true));

            ftpClient.connect(ip, port);// 连接FTP服务器
            ftpClient.login(userName, password);// 登陆FTP服务器
            ftpClient.setDefaultTimeout(10000);
            ftpClient.setConnectTimeout(10000);
            ftpClient.setDataTimeout(10000);

            if (FTPMode.equals("01")) {
                log.info("使用主动模式连接FTP服务器");
                ftpClient.enterLocalActiveMode();
            } else {
                if (FTPMode.equals("02")) {
                    log.info("使用被动模式连接FTP服务器");
                    ftpClient.enterLocalPassiveMode();
                } else {
                    log.error("模式类型错误，使用默认（主动）模式连接FTP服务器");
                }
            }


            ftpClient.setBufferSize(1024);
            //设置文件类型（二进制）
            ftpClient.setFileType(FTPClient.BINARY_FILE_TYPE);


            if (!FTPReply.isPositiveCompletion(ftpClient.getReplyCode())) {
                log.error("连接FTP服务器失败，用户名或密码可能错误！");
                ftpClient.disconnect();
                return null;
            } else {
                log.info("FTP连接成功！");
            }
        } catch (SocketException e) {
            log.error(e.toString());
            log.error("连接FTP服务器失败，IP地址或者端口可能错误！");
            return null;
        } catch (IOException e) {
            log.error(e.toString());
            log.error("FTP的端口错误,请正确配置！");
            return null;
        }
        return ftpClient;
    }

    /**
     * 获取FTPClient对象
     *
     * @return ftpClient FTP客户端对象
     */
    private static FTPClient getFTPClient(String ip, int port, String userName, String password) {
        FTPClient ftpClient = null;

        log.info("开始连接FTP服务器！:"+ip+","+port);

        try {
            ftpClient = new FTPClient();// NOSONAR
            ftpClient.connect(ip, port);// 连接FTP服务器
            ftpClient.login(userName, password);// 登陆FTP服务器
            ftpClient.setDefaultTimeout(10000);
            ftpClient.setConnectTimeout(10000);
            ftpClient.setDataTimeout(10000);
            ftpClient.enterLocalPassiveMode();


            ftpClient.setBufferSize(1024);
            //设置文件类型（二进制）
            ftpClient.setFileType(FTPClient.BINARY_FILE_TYPE);


            if (!FTPReply.isPositiveCompletion(ftpClient.getReplyCode())) {
                log.error("连接FTP服务器失败，用户名或密码可能错误！");
                ftpClient.disconnect();
                return null;
            } else {
                log.info("FTP连接成功！");
            }
        } catch (SocketException e) {
            log.error(e.toString());
            log.error("连接FTP服务器失败，IP地址或者端口可能错误！");
            return null;
        } catch (IOException e) {
            log.error(e.toString());
            log.error("FTP的端口错误,请正确配置！");
            return null;
        }
        return ftpClient;
    }

    /**
     * 下载单个文件
     *
     * @param FTPFilePath   FTP路径
     * @param FTPFileName   FTP文件名
     * @param localFilePath 本地文件路径
     * @param ip            FTP服务器IP
     * @param port          FTP服务器端口
     * @param userName      FTP服务器用户名
     * @param password      FTP服务器密码
     * @return true 下载成功   false 下载失败
     */
    public static boolean downloadFile(String FTPFilePath, String FTPFileName, String localFilePath, String ip,
                                       int port, String userName, String password) {

        FTPClient ftpClient = getFTPClient(ip, port, userName, password);
        if (ftpClient == null) {
            log.error("连接FTP服务器失败！");
            return false;
        } else {
            log.info("开始从FTP服务器下载文件！");
        }

        //FTP服务器根路径字符转换
        if (FTPFilePath.equals(".") || FTPFilePath.equals("./")) {
            FTPFilePath = "/";
        }


        FileOutputStream fos = null;

        try {
            Path parent = Paths.get(localFilePath).getParent();
            //创建目录
            if(!Files.exists(parent)){
                Files.createDirectory(parent); //NOSONAR
            }
            //创建文件
            if(!Files.exists(Paths.get(localFilePath))){
                Files.createFile(Paths.get(localFilePath)); //NOSONAR
            }
            fos = new FileOutputStream(localFilePath); //NOSONAR
            //设置下载目录
            if (!ftpClient.changeWorkingDirectory(FTPFilePath)) {
                log.error("FTP服务器上该路径不存在！");
                return false;
            }
            String changeName = new String(FTPFileName.getBytes("UTF-8"), "iso-8859-1");
            Boolean boo = ftpClient.retrieveFile(changeName, fos); //NOSONAR

            if (boo) {
                log.info("从FTP服务器下载文件成功！");
                fos.close();
                return true;
            } else {
                log.error("从FTP服务器下载文件失败！可能是文件不存在或者名错误");
                fos.close();
                FileUtils.deleteFile(localFilePath);
                return false;
            }
        } catch (IOException e) {
            log.error(e.toString());
            return false;
        } finally {
            try {
                ftpClient.disconnect();
            } catch (IOException e) {
                log.error(e.toString());
                log.error("关闭FTP连接发生异常！");
            }
        }
    }

    public static boolean deleteFile(String ftpFilename, String ip, int port, String userName, String password) throws IOException {
        FTPClient ftpClient = getFTPClient(ip, port, userName, password);
        if (ftpClient == null) {
            log.error("连接FTP服务器失败！");
            return false;
        }
        return ftpClient.deleteFile(ftpFilename);
    }


    /**
     * 下载并删除单个文件
     *
     * @param FTPFilePath   FTP路径
     * @param FTPFileName   FTP文件名
     * @param localFilePath 本地路径
     * @param localFileName 本地文件名
     * @param ip            FTP服务器IP
     * @param port          FTP服务器端口
     * @param userName      FTP服务器用户名
     * @param password      FTP服务器密码
     * @return true 下载成功   false 下载失败
     */
    public static boolean downloadAndDeleteFile(String FTPFilePath, String FTPFileName,
                                                String localFilePath, String localFileName,
                                                String ip, int port, String userName, String password) {
        FTPClient ftpClient = getFTPClient(ip, port, userName, password);

        if (ftpClient == null) {
            log.error("连接FTP服务器失败！");
            return false;
        } else {
            log.info("开始从FTP服务器下载文件！");
        }

        //FTP服务器根路径字符转换
        if (FTPFilePath.equals(".") || FTPFilePath.equals("./")) {
            FTPFilePath = "/";
        }

        //如果本地路径不存在，则创建路径
        if (!(new File(localFilePath).isDirectory())) {
            new File(localFilePath).mkdirs();
        }

        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(localFilePath + localFileName);

            //设置下载目录
            if (!ftpClient.changeWorkingDirectory(FTPFilePath)) {
                log.error("FTP服务器上该路径不存在！");
                return false;
            }

            if (ftpClient.retrieveFile(FTPFileName, fos)) {
                log.info("从FTP服务器下载文件成功！");
                fos.close();
                //删除该文件
                ftpClient.deleteFile(FTPFileName);
                return true;
            } else {
                log.error("从FTP服务器下载文件失败！可能是文件不存在或者名错误");
                fos.close();
                //删除本地文件
                FileUtils.deleteFile(localFilePath + localFileName);
                return false;
            }
        } catch (IOException e) {
            log.error(e.toString());
            return false;
        } finally {
            try {
                ftpClient.disconnect();
            } catch (IOException e) {
                log.error(e.toString());
                log.error("关闭FTP连接发生异常！");
            }
        }
    }

    /**
     * 批量下载并删除
     */
    public static boolean batchDownloadAndDeleteFile(String FTPFilePath, String localFilePath,
                                                     String ip, int port, String userName, String password) {

        FTPClient ftpClient = getFTPClient(ip, port, userName, password);

        if (ftpClient == null) {
            log.error("连接FTP服务器失败！");
            return false;
        } else {
            log.info("开始从FTP服务器下载文件！");
        }

        //FTP服务器根路径字符转换
        if (FTPFilePath.equals(".") || FTPFilePath.equals("./")) {
            FTPFilePath = "/";
        }

        //如果本地路径不存在，则创建路径
        if (!(new File(localFilePath).isDirectory())) {
            new File(localFilePath).mkdirs();
        }

        try {

            //设置下载目录
            if (!ftpClient.changeWorkingDirectory(FTPFilePath)) {
                log.error("FTP服务器上该路径不存在！");
                return false;
            }

            String[] FTPFileNameArray = null;
            String FileName = null;

            FTPFileNameArray = ftpClient.listNames(FTPFilePath);

            for (int i = 0; i < FTPFileNameArray.length; i++) {
                log.info("----------------------------------------------------");
                FileName = FTPFileNameArray[i];
                System.out.println("下载文件：" + FileName);

                FileOutputStream fos = new FileOutputStream(localFilePath + FileName); //NOSONAR

                if (ftpClient.retrieveFile(FileName, fos)) { //NOSONAR
                    log.info("该文件下载成功！");
                    fos.close();
                    //删除该文件
                    ftpClient.deleteFile(FileName);
                } else {
                    log.error("该文件下载失败！");
                    fos.close();
                    //删除本地文件
                    FileUtils.deleteFile(localFilePath + FTPFilePath);
                }
                log.info("----------------------------------------------------");
            }
            return true;
        } catch (IOException e) {
            log.error(e.toString());
            return false;
        } finally {
            try {
                ftpClient.disconnect();
            } catch (IOException e) {
                log.error(e.toString());
                log.error("关闭FTP连接发生异常！");
            }
        }
    }

    /**
     * 上传单个文件
     *
     * @param FTPFilePath   FTP路径
     * @param FTPFileName   FTP文件名
     * @param localFilePath 本地文件路径
     * @param ip            FTP服务器IP
     * @param port          FTP服务器端口
     * @param userName      FTP服务器用户名
     * @param password      FTP服务器密码
     * @return true 上传成功   false 上传失败
     */
    public static boolean uploadToFTP(String FTPFilePath, String FTPFileName, String localFilePath,
                                      String ip, int port, String userName, String password, String FTPMode) {

        FTPClient ftpClient = getFTPClient(ip, port, userName, password, FTPMode);
        if (ftpClient == null) {
            log.error("连接FTP服务器失败！");
            return false;
        } else {
            log.info("开始向FTP服务器上传文件！");
        }
        ftpClient.setAutodetectUTF8(true);

//        if (PropertyHelper.getPropertyValue("ftpPassFlag").equals("1")) {
//            if (FTPFilePath.equals(".") || FTPFilePath.equals("./")) {
//                FTPFilePath = "/";
//            }
//        }

        FileInputStream fis = null;

        try {
            File srcFile = new File(localFilePath);
            fis = new FileInputStream(srcFile); //NOSONAR

            //设置上传目录
            if (!ftpClient.changeWorkingDirectory(FTPFilePath)) {
                log.error("FTP服务器上该路径不存在！");
                return false;
            }
            boolean b = ftpClient.storeFile(FTPFileName, fis); //NOSONAR
            if (b) {
                log.info("向FTP服务器上传文件成功！");
                return true;
            } else {
                log.error("向FTP服务器上传文件失败！");
                return false;
            }

        } catch (Exception e) {
            log.error(e.toString());
            log.error("向FTP服务器上传文件失败！");
            return false;
        } finally {
            try {
                fis.close();
                ftpClient.disconnect();
            } catch (IOException e) {
                log.error(e.toString());
                log.error("关闭FTP连接发生异常！");
            }
        }
    }
}
