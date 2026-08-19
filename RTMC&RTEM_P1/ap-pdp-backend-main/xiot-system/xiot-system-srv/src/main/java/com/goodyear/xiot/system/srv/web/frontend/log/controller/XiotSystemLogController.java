package com.goodyear.xiot.system.srv.web.frontend.log.controller;



import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.vo.XiotSystemTenantVo;
import com.goodyear.xiot.system.srv.service.XiotSystemLogService;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.XiotSystemFileController;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.RUtils;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.XiotSystemFileUtil;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.vo.XiotSystemLogListVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemLogVo;
import com.goodyear.xiot.system.srv.service.XiotSystemLogService;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.XiotSystemFileController;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.RUtils;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.XiotSystemFileUtil;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.XiotSystemLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 日志表  前端控制器
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
@RestController
@RequestMapping(value="/system/log",method= RequestMethod.POST)
public class XiotSystemLogController extends SystemBaseController {

    @Autowired // NOSONAR
    private XiotSystemLogService logService;

    @Autowired // NOSONAR
    private XiotSystemFileUtil fileUtil;
    @Autowired // NOSONAR
    private XiotSystemFileController fileController;

    @RequestMapping(value="/list",method=RequestMethod.POST)
    public R<Page<XiotSystemLogVo>> list(@RequestParam(value = "current", defaultValue = "0")Long current, @RequestParam(value = "size", defaultValue = "10")Long size, @RequestBody XiotSystemLogListVo vo){

        R<Page<XiotSystemLogVo>> voPage=logService.getVoListByPage(checkPage(current,size),vo);
        return  voPage;
    }

    @RequestMapping(value="/page",method=RequestMethod.POST)
    public R<Page<XiotSystemLogVo>> getPage(@RequestParam(value = "current", defaultValue = "0")Long current,
                                            @RequestParam(value = "size", defaultValue = "10")Long size,
                                            @RequestBody XiotSystemLogListVo vo){

        Page<XiotSystemLog> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);
        logService.getPage(page, vo.getStartDate(), vo.getEndDate(), vo.getSource(), vo.getIsBusiness(), vo.getBusinessType(), vo.getKeyword());

        Page<XiotSystemLogVo> voPage = new Page<>();
        BeanCopyUtil.copyProperties(page, voPage);
        List<XiotSystemLogVo> xiotSystemLogVoList = BeanCopyUtil.copyListProperties(page.getRecords(), XiotSystemLogVo::new);
        voPage.setRecords(xiotSystemLogVoList);

        R<Page<XiotSystemLogVo>> result = new R<>();
        result.setCode(R.SUCCESS);
        result.setData(voPage);
        return result;
    }

    @RequestMapping(value="/delete",method=RequestMethod.POST)
    public R delete(@RequestParam("ids") List<Long> ids){
        return RUtils.checkResults(logService.removeByIds(ids), RUtils.OperaType.delete);
    }

    @RequestMapping(value="/export",method=RequestMethod.POST)
    public ResponseEntity<byte[]> export(@RequestParam("ids") List<Long> ids) throws IOException {

        File file=new File(fileUtil.createLogFile(fileUtil.getFileNameByCurrentTime(".csv")));
        BufferedWriter writer=new BufferedWriter(new FileWriter(file)); // NOSONAR
        List<XiotSystemLog> logList=logService.getListByIds(ids);
        for (XiotSystemLog log:logList){
            writer.append(String.valueOf(log.getUserId()));
            writer.append(",");
            writer.append(log.getOperation());
            writer.append(",");
            writer.append(log.getMethod());
            writer.append(",");
            writer.append(log.getParams());
            writer.append(",");
            writer.append(log.getIp());
            writer.append(",");
            writer.append(String.valueOf(log.getCreateTime()));
            writer.append(",");
            writer.append(String.valueOf(log.getUpdateTime()));
            writer.newLine();
        }
        writer.close();
        fileUtil.setTmpFile(file.getAbsolutePath());

        return  fileController.downloadByPath(file.getAbsolutePath());

    }


}
