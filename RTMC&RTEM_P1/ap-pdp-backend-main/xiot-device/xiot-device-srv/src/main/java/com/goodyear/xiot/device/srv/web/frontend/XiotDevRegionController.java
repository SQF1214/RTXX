package com.goodyear.xiot.device.srv.web.frontend;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevRegion;
import com.goodyear.xiot.device.srv.service.XiotDevRegionService;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.vo.XiotDevRegionVo;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import com.goodyear.xiot.device.srv.base.controller.DevBaseController;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * 设备区域表 前端控制器
 *
 * @author SPF
 * @since 2021-11-16
 */
@RestController
@RequestMapping("/dev/region")
@Api(tags = "区域控制器")
public class XiotDevRegionController extends DevBaseController {

    @Resource
    private XiotDevRegionService regionService;

    /**
     * 通过id查找
     *
     * @param id 主键
     * @return
     */
    @RequestMapping(value = "/get", method = RequestMethod.POST)
    @ApiOperation("查看区域详情")
    public R<XiotDevRegion> get(@RequestParam Long id) {
        XiotDevRegion xiotDevRegionEntity = regionService.getById(id);
        return new R<>(xiotDevRegionEntity);
    }

    @RequestMapping(value = "/list", method = RequestMethod.POST)
    @ApiOperation("查看区域列表")
    public R<Page<XiotDevRegionVo>> listRegion(@RequestParam Long current, @RequestParam Long size, @RequestBody XiotDevRegionVo model) throws Exception {

        LambdaQueryWrapper<XiotDevRegion> qw = Wrappers.<XiotDevRegion>lambdaQuery()
                .eq(model.getRegionId() != null, XiotDevRegion::getRegionId, model.getRegionId())
                .like(StringUtils.isNotBlank(model.getProvince()), XiotDevRegion::getProvince, model.getProvince())
                .like(StringUtils.isNotBlank(model.getRegionName()), XiotDevRegion::getRegionName, model.getRegionName());
        Page<XiotDevRegionVo> page = regionService.getPage(new Page<>(current, size), qw);
        return new R<>(page);
    }

    @RequestMapping(value = "/update", method = RequestMethod.POST)
    @ApiOperation("修改区域")
    @OperatorLog(operation ="修改区域",operatorType = OperatorType.SYSTEM)
    public R<XiotDevRegionVo> updateRegion(@RequestBody @Validated({UpdateValidate.class}) XiotDevRegionVo regionVo) {

        XiotDevRegion regionDo = new XiotDevRegion();
        BeanUtils.copyProperties(regionVo, regionDo);
        LambdaQueryWrapper<XiotDevRegion> qw = Wrappers.<XiotDevRegion>lambdaQuery().eq(XiotDevRegion::getRegionName, regionVo.getRegionName());
        List<XiotDevRegion> list = regionService.list(qw);
        if (list.size() == 1 && !list.get(0).getRegionId().equals(regionVo.getRegionId())) {
            return new R<>(R.FAIL, "【区域名称不可重复】", regionVo);
        }
        regionDo.setTenantId(BizContext.getTenantId());
        regionDo.setUpdateUser(BizContext.getUserId());
        regionService.updateById(regionDo);
        return new R<>(R.SUCCESS, "【修改区域】成功", regionVo);

    }

    @RequestMapping(value = "/add", method = RequestMethod.POST)
    @ApiOperation("添加区域")
    @OperatorLog(operation ="添加区域",operatorType = OperatorType.SYSTEM)
    public R<XiotDevRegion> addRegion(@RequestBody @Validated({InsertValidate.class}) XiotDevRegionVo regionVo) {

        XiotDevRegion regionDo = new XiotDevRegion();
        BeanUtils.copyProperties(regionVo, regionDo);
        LambdaQueryWrapper<XiotDevRegion> qw = Wrappers.<XiotDevRegion>lambdaQuery().eq(XiotDevRegion::getRegionName, regionVo.getRegionName());
        if (regionService.count(qw) >= 1) {
            return new R<>(R.FAIL, "【区域名称不可重复】", regionDo);
        }
        regionDo.setTenantId(BizContext.getTenantId());
        regionDo.setCreateUser(BizContext.getUserId());
        regionDo.setUpdateUser(BizContext.getUserId());
        regionService.save(regionDo);
        return new R<>(R.SUCCESS, "【新增区域】成功", regionDo);
    }

    @RequestMapping(value = "/delete", method = RequestMethod.POST)
    @ApiOperation("删除区域")
    @OperatorLog(operation ="删除区域",operatorType = OperatorType.SYSTEM)
    public R<Long> deleteRegion(@RequestParam("regionId") Long regionId) {
        regionService.deleteRegion(regionId);
        return new R<>(R.SUCCESS, "【删除区域】成功", regionId);
    }

}
