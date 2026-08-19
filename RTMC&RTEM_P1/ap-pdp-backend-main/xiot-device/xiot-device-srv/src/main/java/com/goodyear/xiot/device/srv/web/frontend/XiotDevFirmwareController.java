package com.goodyear.xiot.device.srv.web.frontend;


import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.device.srv.entity.XiotDevFirmware;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.service.XiotDevFirmwareService;
import com.goodyear.xiot.device.srv.service.XiotDevProdService;
import com.goodyear.xiot.system.api.service.ISystemRpcApi;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.vo.DevFirmwareAddVo;
import com.goodyear.xiot.device.srv.entity.XiotDevFirmware;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.service.XiotDevFirmwareService;
import com.goodyear.xiot.device.srv.service.XiotDevProdService;
import com.goodyear.xiot.system.api.service.ISystemRpcApi;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.BeanUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.List;

/**
 * <p>
 * 设备固件包管理表 前端控制器
 * </p>
 *
 * @author 余卫青
 * @since 2024-02-28
 */
@RestController
@RequestMapping("/dev/firmware")
@Api(tags = "设备固件包管理控制器")
public class XiotDevFirmwareController {
    @Resource
    private XiotDevFirmwareService firmwareService;
    @Resource
    private ISystemRpcApi iSystemRpcApi;
    @Resource
    private XiotDevProdService prodService;

    @PostMapping("/addFirmware")
    @ApiOperation("添加设备固件包")
    public R<XiotDevFirmware> addFirmware(@RequestBody @Validated DevFirmwareAddVo addVo) {
        XiotDevProd xiotDevProd = prodService.getById(addVo.getProdId());
        if (xiotDevProd == null) {
            return new R<>(R.FAIL, "设备类型不存在无法上传", null);
        }
        XiotDevFirmware devFirmware = new XiotDevFirmware();
        BeanUtils.copyProperties(addVo, devFirmware);
        firmwareService.save(devFirmware);
        return new R<>(devFirmware);
    }

    @PostMapping("/listByProdId")
    @ApiOperation("获取指定设备类型的所有固件包")
    public R<List<XiotDevFirmware>> listByProdId(@RequestParam Long prodId) {
        List<XiotDevFirmware> firmwareList = firmwareService.list(Wrappers.<XiotDevFirmware>lambdaQuery().eq(XiotDevFirmware::getProdId, prodId));
        return new R<>(firmwareList);
    }

    @GetMapping("/deleteById")
    @ApiOperation("根据id删除指定固件包")
    public R<Long> deleteById(@RequestParam("id") Long id) throws IOException {
        XiotDevFirmware devFirmware = firmwareService.getById(id);
        if (devFirmware != null) {
            iSystemRpcApi.deleteFile(devFirmware.getUrl());
            firmwareService.removeById(id);
        }
        return new R<>(id);
    }

}
