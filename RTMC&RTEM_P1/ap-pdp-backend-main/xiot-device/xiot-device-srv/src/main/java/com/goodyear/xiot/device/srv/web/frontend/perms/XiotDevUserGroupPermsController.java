package com.goodyear.xiot.device.srv.web.frontend.perms;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.vo.XiotDevDeviceVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevPermsVo;
import com.goodyear.xiot.device.api.validate.UserGroupValidate;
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
 * @date 2022/1/7 10:17
 **/
@Slf4j
@RestController
@RequestMapping("/dev/perms/userGroup")
@Api(tags = "用户组权限控制器")
public class XiotDevUserGroupPermsController {
    @Resource
    XiotDevDeviceService deviceService;
    @Resource
    private XiotDevPermsService permsService;

    @RequestMapping(value = "/shareDeviceBind", method = RequestMethod.POST)
    @ApiOperation("分享设备至其他用户组")
    public R<String> shareDeviceBind(@RequestParam @NotEmpty List<Long> targetId, @RequestParam Long devId) {
        permsService.shareDeviceBind(targetId, devId);
        return new R<>(null, "【分享设备至其他用户组】成功");
    }

    @RequestMapping(value = "/bindDevice", method = RequestMethod.POST)
    @ApiOperation("绑定设备")
    public R<String> bindDevice(@RequestParam Long groupId, @RequestParam @NotEmpty List<Long> devId) {
        permsService.groupBindDeviceList(devId, groupId);
        return new R<>(null, "【批量绑定设备】成功");
    }

    @RequestMapping(value = "/unbindDevice", method = RequestMethod.POST)
    @ApiOperation("删除设备绑定")
    public R<String> unbindDevice(@RequestParam Long oldGroupId, @RequestParam @NotEmpty List<Long> devId) {
        permsService.unbindGroupDevice(devId, oldGroupId);
        return new R<>(null, "【删除设备绑定】成功");
    }

    @RequestMapping(value = "/getDeviceByGroupId", method = RequestMethod.POST)
    @ApiOperation("根据用户组id获取设备列表")
    public R<Page<XiotDevDeviceVo>> getDeviceByGroupId(@RequestParam Long current, @RequestParam Long size, @RequestBody @Validated({UserGroupValidate.class}) XiotDevPermsVo xiotDevPermsVo) {
        Page<XiotDevDeviceVo> voPage = permsService.getDeviceByUserOrGroupId(new Page<>(current, size), xiotDevPermsVo, XiotDevConstant.DEV_PERM_TYPE_USERGROUP);
        return new R<>(voPage);
    }

    @RequestMapping(value = "/getStatusByGroupId", method = RequestMethod.POST)
    @ApiOperation("根据用户组id获取设备各种状态数量")
    public R<Map<String, Integer>> getStatusByGroupId(@RequestParam Long groupId) {
        Map<String, Integer> status = deviceService.getStatus(null, groupId, XiotDevConstant.DEV_PERM_TYPE_USERGROUP);
        return new R<>(status);
    }

    @RequestMapping(value = "/getUnbindDevice", method = RequestMethod.POST)
    @ApiOperation("获取未绑定用户组的设备列表")
    public R<Page<XiotDevDeviceVo>> getUnbindDevice(@RequestParam Long current, @RequestParam Long size,
                                                    @RequestBody @Validated(value = {UserGroupValidate.class}) XiotDevPermsVo xiotDevPermsVo) {
        Page<XiotDevDeviceVo> voPage = permsService.getGroupUnbindDevice(new Page<>(current, size), xiotDevPermsVo);
        return new R<>(voPage);
    }
}
