package com.goodyear.xiot.system.srv.web.frontend.log.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.vo.XiotSystemLogListVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemLogVo;
import com.goodyear.xiot.system.srv.service.OperationPanelLogService;
import com.goodyear.xiot.system.srv.service.XiotSystemLogService;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.XiotSystemFileController;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.RUtils;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.XiotSystemFileUtil;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.OperationPanelLog;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.XiotSystemLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

/**
 * <p>
 * 功能区操作日志表  前端控制器
 * </p>
 *
 */
@RestController
@RequestMapping(value="/system/panelLog",method= RequestMethod.POST)
public class OperationPanelLogController extends SystemBaseController {

    @Autowired // NOSONAR
    private OperationPanelLogService operationPanelLogService;

    @Autowired // NOSONAR
    private XiotSystemFileUtil fileUtil;
    @Autowired // NOSONAR
    private XiotSystemFileController fileController;

    @RequestMapping(value="/add",method=RequestMethod.POST)
    public R list(@RequestBody OperationPanelLog vo){
        operationPanelLogService.addLog(vo);
        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }


}
