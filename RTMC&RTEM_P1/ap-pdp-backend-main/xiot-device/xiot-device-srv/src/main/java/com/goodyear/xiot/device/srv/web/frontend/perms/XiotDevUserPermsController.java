package com.goodyear.xiot.device.srv.web.frontend.perms;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.vo.XiotDevDeviceVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevPermsVo;
import com.goodyear.xiot.device.api.validate.UserValidate;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/1/6 9:29
 **/
@Slf4j
@RestController
@RequestMapping("/dev/perms/user")
@Api(tags = "用户权限控制器")
public class XiotDevUserPermsController {
    @Resource
    XiotDevDeviceService deviceService;
    @Resource
    private XiotDevPermsService permsService;

    @RequestMapping(value = "/transferDevice", method = RequestMethod.POST)
    @ApiOperation("转移设备绑定")
    public R<String> transferDevice(@RequestParam Long oldUserId, @RequestParam Long newUserId, @RequestParam Long devId) {
        permsService.transferDevice(oldUserId, newUserId, devId);
        return new R<>(null, "【转移设备绑定】成功");
    }

    @RequestMapping(value = "/bindDevice", method = RequestMethod.POST)
    @ApiOperation("绑定设备")
    public R<String> bindDevice(@RequestParam Long userId, @RequestParam @NotEmpty List<Long> devId) {
        permsService.userBindDeviceList(devId, userId);
        return new R<>(null, "【批量绑定设备】成功");
    }

    @RequestMapping(value = "/unbindDevice", method = RequestMethod.POST)
    @ApiOperation("删除设备绑定")
    public R<String> unbindDevice(@RequestParam Long oldUserId, @RequestParam @NotEmpty List<Long> devId) {

        permsService.unbindDevice(XiotDevConstant.DEV_PERM_TYPE_USER, oldUserId, XiotDevConstant.DEV_PERM_TYPE_DEVICE, devId);
        return new R<>(null, "【删除设备绑定】成功");
    }

    @RequestMapping(value = "/getDeviceByUserId", method = RequestMethod.POST)
    @ApiOperation("根据用户id获取设备列表")
    public R<Page<XiotDevDeviceVo>> getDeviceByUserId(@RequestParam Long current, @RequestParam Long size, @RequestBody @Validated({UserValidate.class}) XiotDevPermsVo xiotDevPermsVo) {
        Page<XiotDevDeviceVo> voPage = permsService.getDeviceByUserOrGroupId(new Page<>(current, size), xiotDevPermsVo, XiotDevConstant.DEV_PERM_TYPE_USER);
        return new R<>(voPage);
    }

    @RequestMapping(value = "/getStatusByUserId", method = RequestMethod.POST)
    @ApiOperation("根据用户id获取设备各种状态数量")
    public R<Map<String, Integer>> getDeviceStatusByUserId(@RequestParam Long userId) {
        Map<String, Integer> status = deviceService.getStatus(null, userId, XiotDevConstant.DEV_PERM_TYPE_USER);
        return new R<>(status);
    }

    @RequestMapping(value = "/getUnbindDevice", method = RequestMethod.POST)
    @ApiOperation("获取未绑定用户的设备列表")
    public R<Page<XiotDevDeviceVo>> getUnbindDevice(@RequestParam Long current, @RequestParam Long size, @RequestBody XiotDevPermsVo xiotDevPermsVo) {
        Page<XiotDevDeviceVo> voPage = permsService.getUserUnbindDevice(new Page<>(current, size), xiotDevPermsVo);
        return new R<>(voPage);
    }


}
