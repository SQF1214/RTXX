package com.goodyear.xiot.device.srv.web.frontend;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.entity.XiotDevProtocol;
import com.goodyear.xiot.device.srv.mapper.ProtocolMapper;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.vo.ProtocolVo;
import com.goodyear.xiot.device.srv.entity.XiotDevProtocol;
import com.goodyear.xiot.device.srv.mapper.ProtocolMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 设备接入协议表 前端控制器
 *
 * @author 余卫青
 * @since 2023-10-27
 */
@RestController
@RequestMapping("/dev/protocol")
@Api(tags = "设备接入控制器")
public class ProtocolController {
    @Resource
    private ProtocolMapper protocolMapper;

    @GetMapping("/page")
    @ApiOperation("分页获取设备接入")
    public R<Page<ProtocolVo>> page(Page<XiotDevProtocol> page) {
        Page<ProtocolVo> voPage = protocolMapper.getPage(page);
        return new R<>(voPage);
    }

}
