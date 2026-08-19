package com.goodyear.xiot.device.srv.web.frontend;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.service.XiotDevOfflineService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.vo.XiotDevOfflineReqVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevOfflineVo;
import com.goodyear.xiot.device.srv.service.XiotDevOfflineService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.io.IOException;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/12/20 14:49
 **/
@Slf4j
@RestController
@RequestMapping("/dev/deviceOffline")
@Api(tags = "设备离线日志控制器")
public class XiotDevOfflineController {
    @Resource
    private XiotDevOfflineService offlineService;

    @RequestMapping(value = "/page", method = RequestMethod.POST)
    @ApiOperation("获取设备离线日志")
    public R<Page<XiotDevOfflineVo>> page(@RequestBody XiotDevOfflineReqVo resqVo, Page<XiotDevOfflineVo> page) throws IOException {
        Page<XiotDevOfflineVo> voPage = offlineService.pageByDateTime(resqVo, page);
        return new R<>(voPage);

    }
}
