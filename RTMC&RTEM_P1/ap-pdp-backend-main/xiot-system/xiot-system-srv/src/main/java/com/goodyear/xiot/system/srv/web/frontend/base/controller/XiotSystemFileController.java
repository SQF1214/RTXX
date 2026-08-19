package com.goodyear.xiot.system.srv.web.frontend.base.controller;

import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.exception.ErrorCodeEnum;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.XiotSystemFileUtil;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.constraints.NotNull;
import java.io.*;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.util.Base64;

/**
 * @program: xiot_platform
 * @description: 黑名单
 * @author: hcy
 * @create: 2020-03-05 14:16
 */
@RestController
@RequestMapping(value="/system/file",method=RequestMethod.POST)
@Slf4j
@RefreshScope
public class XiotSystemFileController extends SystemBaseController {

    private static final String IconFile="icon";
    private static final String MonitorFile="monitor";
    private static final String DeviceFile="device";


    @Autowired // NOSONAR
    private XiotSystemFileUtil fileUtil;


    /**
     * 上传文件
     *
     * @param file
     * @param module  哪个模块的文件。不用模块不同存储位置
     * @return
     */

    @RequestMapping(value="/uploadFile",method=RequestMethod.POST)
    @Log("文件上传")
    public R<String> uploadFile(@RequestParam("file") MultipartFile file, @RequestParam(value = "module",required = false) String module) throws IOException {
        log.info("************收到文件上传请求");

        if (file.isEmpty()) {
            log.info("文件为空");
            throwParamException();
        }
        String fileName=file.getOriginalFilename();

        String tmpFilePath =fileUtil.getLocaldir()+ fileName;

        File newFile = new File(tmpFilePath);
        if(!newFile.getParentFile().exists()){ //NOSONAR
            newFile.getParentFile().mkdirs(); //NOSONAR
        }
        if (newFile.exists()){ //NOSONAR
            //重名的旧覆盖。不要影响。因为好像monitor那边要保持原来的名字。所以就不统一命名了。
            newFile.delete(); // NOSONAR
        }

        OutputStream os = null;
        InputStream in = null;
        try {
            os = new FileOutputStream(newFile); //NOSONAR
            in = file.getInputStream();
            IOUtils.copy(in, os);
            os.flush(); //关闭流
            in.close();
            os.close();
        } catch (Exception e) {
            log.error(e.toString());
            
            throw new BusinessException(ErrorCodeEnum.SYS_ERR);
        }

        log.info("************文件保存成功，文件名：" + tmpFilePath);

        String ftpFilePath="";
        if (module==null){
            ftpFilePath=fileUtil.setTmpFile(tmpFilePath);
        }else if (module.equals(IconFile)){
            ftpFilePath=fileUtil.setIcon(tmpFilePath);
        }else if (module.equals(MonitorFile)){
            ftpFilePath=fileUtil.setMonitor(tmpFilePath);
        }else if (module.equals(DeviceFile)){
            ftpFilePath=fileUtil.setDeviceFile(tmpFilePath);
        }else{
            ftpFilePath=fileUtil.setTmpFile(tmpFilePath);
        }
        R<String> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(ftpFilePath);
        return r;
    }

    /**
     * 下载文件
     * @param filePath
     * @return
     * @throws IOException
     */
    public ResponseEntity<byte[]> downloadByPath(String filePath) throws IOException {
        File file = new File(filePath);
        byte[] body = null;
        InputStream is = new FileInputStream(file); // NOSONAR
        body = new byte[is.available()]; // NOSONAR
        is.read(body); // NOSONAR
        HttpHeaders headers = new HttpHeaders();
        headers.add("Content-Disposition", "attchement;filename=" + file.getName());
        HttpStatus statusCode = HttpStatus.OK;
        ResponseEntity<byte[]> entity = new ResponseEntity<>(body, headers, statusCode);
        return entity;
    }

    @RequestMapping(value="/getImage",produces = MediaType.IMAGE_JPEG_VALUE,method=RequestMethod.POST)
    @Log("获取文件")
    public byte[] getImage(@RequestParam("path") String path) throws IOException {
        String name= URLDecoder.decode(path,"UTF-8");
        File file =new File(fileUtil.getIcon(name));
        log.info("获取文件:"+name+",存在？"+file.exists()+",路径:"+file.getAbsolutePath()); //NOSONAR

        FileInputStream inputStream = new FileInputStream(file); //NOSONAR
        byte[] bytes = new byte[inputStream.available()];
        inputStream.read(bytes, 0, inputStream.available());
        return bytes;
    }

    String getDir(String... pathArr){
        StringBuffer buffer=new StringBuffer();
        Boolean nextNeedSpear=false;
        for (String path:pathArr){
            if (path==null){
                continue;
            }
            if (nextNeedSpear){
                buffer.append("/");
            }
            if (path.endsWith("/")){
                nextNeedSpear=false;
            }else{
                nextNeedSpear=true;
            }
            buffer.append(path);
        }

        return buffer.toString();
    }

    /**
     * 读取文件
     * @param filePath
     * @return
     * @throws IOException
     */
    @RequestMapping(value = "/readFile")
    public R<String> readFile(@NotNull @RequestParam("fileName") String filePath, @RequestParam(value = "module",required = false) String module) throws IOException {
        String context = "";
        BufferedReader br=null;
        try {
            String ftpFilePath="";
            if (module==null){
                ftpFilePath=fileUtil.getTmpFile(filePath);

            }else if (module.equals(IconFile)){
                ftpFilePath=fileUtil.getIcon(filePath);
            }else if (module.equals(MonitorFile)){
                ftpFilePath=fileUtil.getMonitor(filePath);
            }else if (module.equals(DeviceFile)){
                ftpFilePath=fileUtil.getDeviceFile(filePath);
            }else{
                ftpFilePath=fileUtil.getTmpFile(filePath);
            }
            File file=new File(ftpFilePath);


            br = new BufferedReader(new FileReader(file)); //NOSONAR
            String line = "";
            while ((line = br.readLine()) != null) {
                context += line + "\r\n";
            }
        }catch (Exception e) {
            log.error("文件读取异常" + e.toString());
            
            throw e;
        }finally{
            if(br!=null){
                try {
                    br.close();
                } catch (IOException e) {
                    log.error(e.toString());
                    throw e;// NOSONAR
                }
            }
        }

        R<String> result = new R<>();
        result.setCode(R.SUCCESS);
        result.setData(context);
        return result;
    }

    @RequestMapping(value = "/icon/base64", method = RequestMethod.POST)
    @ApiOperation("地图上获取产品图标")
    public R<String> getImageBase64Public(@RequestParam("path") String filePath) {
        return new R<>(getImageBase64(filePath));
    }


    /**
     * 根据地图图片地址获取base64数据
     *
     * @param filePath 文件地址
     * @return
     */
    public String getImageBase64(String filePath) {
        Base64.Encoder encoder = Base64.getEncoder();
        try {
            File file = new File(fileUtil.getIcon(filePath));
            log.info("获取文件:" + filePath + ",存在？" + file.exists() + ",路径:" + file.getAbsolutePath()); //NOSONAR
            if (file.exists()) { //NOSONAR
                InputStream in = Files.newInputStream(file.toPath()); //NOSONAR
                byte[] data = new byte[in.available()];
                in.read(data); // NOSONAR
                in.close();
                String str = new String(encoder.encode(data));
                if (!str.startsWith("data:image/jpg;base64,")) {
                    str = "data:image/jpg;base64," + str;
                }
                return str;
            } else {
                log.error("文件不存在:" + filePath);
            }
        } catch (Exception e) {
            log.error(e.toString());
            
        }
        return "";
    }
}
