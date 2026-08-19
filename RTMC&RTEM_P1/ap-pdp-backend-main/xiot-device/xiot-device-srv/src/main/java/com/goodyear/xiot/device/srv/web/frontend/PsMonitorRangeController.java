package com.goodyear.xiot.device.srv.web.frontend;


import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
import com.goodyear.xiot.device.srv.service.PsMonitorPosService;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.dto.RangeExportDto;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPageReqVo;
import com.goodyear.xiot.device.api.model.vo.PsMonitorRangeAddVo;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import com.goodyear.xiot.device.srv.util.DeviceUtils;
import com.goodyear.xiot.device.srv.web.share.vo.RangeVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

/**
 * 设备监测片区表 前端控制器
 *
 * @author 余卫青
 * @since 2023-09-11
 */

@Slf4j
@RestController
@RequestMapping(value = "/dev/psMonitorRange", method = RequestMethod.POST)
@Api(tags = "设备监测片区")
public class PsMonitorRangeController {
    @Resource
    private PsMonitorRangeService rangeService;


    @ApiOperation("查询检测片区")
    @PostMapping("/page")
    public R<List<RangeVo>> page(String systemtype) {
        List<RangeVo> rangeVos = rangeService.listRange(systemtype);
        return new R<>(rangeVos);
    }

    @PostMapping(value = "/getRangeData")
    @ApiOperation("根据systemtype获取片区数据")
    public R<List<RangeVo>> getRangeData(@RequestBody PsMonitorPageReqVo reqVo) {
        List<RangeVo> rangeData = rangeService.getRangeData(reqVo);
        return new R<>(rangeData);
    }

    @PostMapping(value = "/add")
    @ApiOperation("新增片区")
    @OperatorLog(operation = "新增片区", operatorType = OperatorType.SYSTEM)
    public R<PsMonitorRange> add(@RequestBody @Validated({InsertValidate.class}) PsMonitorRangeAddVo addVo) {
        PsMonitorRange psMonitorRange = new PsMonitorRange();
        if (addVo.getRangeParentId().equals(PsMonitorRangeService.PARENT_RANGE_ID)) {
            return new R<>(R.FAIL, "不允许新增根片区", psMonitorRange);
        }
        BeanUtils.copyProperties(addVo, psMonitorRange);
        psMonitorRange.setCreateBy(BizContext.getUserId());
        psMonitorRange.setMonitorRangeId(null);
        psMonitorRange.insert();
        //修改片区数据后更新片区类型
        rangeService.updateRangeType();
        return new R<>(psMonitorRange);
    }

    @PostMapping(value = "/update")
    @ApiOperation("修改片区")
    @OperatorLog(operation = "修改片区", operatorType = OperatorType.SYSTEM)
    public R<PsMonitorRangeAddVo> update(@RequestBody @Validated({UpdateValidate.class}) PsMonitorRangeAddVo addVo) {
        rangeService.update(Wrappers.<PsMonitorRange>lambdaUpdate().set(PsMonitorRange::getMonitorRangeName, addVo.getMonitorRangeName()).eq(PsMonitorRange::getMonitorRangeId, addVo.getMonitorRangeId()));
        return new R<>(addVo);
    }

    @Resource
    private PsMonitorPosService posService;

    @RequestMapping(value = "/delete")
    @ApiOperation("删除片区")
    @OperatorLog(operation = "删除片区", operatorType = OperatorType.SYSTEM)
    public R<Long> delete(Long rangeId) {
        int count = rangeService.count(Wrappers.<PsMonitorRange>lambdaQuery().eq(PsMonitorRange::getRangeParentId, rangeId));
        if (count > 0) {
            return new R<>(R.FAIL, "片区下还有子片区，无法删除", rangeId);
        }
        //是最后一级片区的话判断是否存在点位
        int count2 = posService.count(Wrappers.<PsMonitorPos>lambdaQuery().eq(PsMonitorPos::getMonitorRangeId, rangeId));
        if (count2 > 0) {
            return new R<>(R.FAIL, "片区下有关联点位，请取消关联后在删除", rangeId);
        }
        rangeService.removeById(rangeId);
        return new R<>(rangeId, "删除成功");

    }

    @RequestMapping(value = "/export", method = RequestMethod.GET)
    @ApiOperation("导出片区列表")
    public void export(HttpServletResponse response, @RequestParam String rangeType) throws IOException {
        List<RangeExportDto> exportPos = rangeService.getExportRange(rangeType);
        File file = DeviceUtils.exportRange(exportPos);
        DeviceUtils.setOutputStream(response, Files.newInputStream(file.toPath()), file.getName());
    }


}
