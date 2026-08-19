package com.goodyear.xiot.device.srv.web.frontend;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.resource.ResourceUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.base.dto.PosExportDto;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.mapper.PsMonitorPosMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.service.PsMonitorPosService;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import com.goodyear.xiot.device.srv.util.DeviceUtils;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.vo.PosMonitorAddVo;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPageReqVo;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPosVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 设备监测点位表 前端控制器
 *
 * @author 余卫青
 * @since 2023-09-11
 */
@Slf4j
@RestController
@RequestMapping("/dev/psMonitorPos")
@Api(tags = "设备检测点位")
public class PsMonitorPosController {
    @Resource
    private PsMonitorPosService posService;
    @Resource
    private PsMonitorPosMapper posMapper;
    @Resource
    private XiotDevDeviceMapper deviceMapper;
    @Resource
    private PsMonitorRangeService rangeService;


    @PostMapping("/page")
    @ApiOperation("分页查询点位列表")
    public R<Page<PsMonitorPosVo>> page(Page<PsMonitorPos> page, @RequestBody PsMonitorPageReqVo reqVo) {
        return new R<>(posService.page(page, reqVo));
    }

    @PostMapping("/addOrUpdate")
    @ApiOperation("添加或修改点位")
    @OperatorLog(operation = "添加或修改点位", operatorType = OperatorType.SYSTEM)
    public R<PsMonitorPos> add(@RequestBody PosMonitorAddVo addVo) {
        PsMonitorPos monitorPos = new PsMonitorPos();
        BeanUtils.copyProperties(addVo, monitorPos);
        //判断片区是否存在
        PsMonitorRange range = rangeService.getById(addVo.getMonitorRangeId());
        if (addVo.getMonitorRangeId() != null && range == null) {
            return new R<>(R.FAIL, "所选片区不存在，请重新选择", null);
        }
        monitorPos.setCreateBy(BizContext.getUserId());
        //判断添加的点位是否被逻辑删除
        PsMonitorPos tempPos = posMapper.getByIdWithoutDelete(addVo.getPosId());
        if (tempPos != null) {
            //被逻辑删除后进行恢复
            tempPos.setCreateTime(LocalDateTime.now());
            tempPos.setIsDelete(DeviceConstant.NOT_DELETE);
            //先将is_delete标志修改为未删除，在调用mp的方法进行修改
            posMapper.updateByIdWithoutDelete(addVo.getPosId());
            boolean flag = tempPos.updateById();
            if (flag) {
                return new R<>(monitorPos, "已从被删除库中恢复点位");
            } else {
                return new R<>(R.FAIL, "恢复失败", monitorPos);
            }
        }
        monitorPos.insertOrUpdate();
        return new R<>(monitorPos);
    }


    @GetMapping("/detail")
    @ApiOperation("查看点位详情")
    public R<PsMonitorPosVo> detail(@RequestParam("id") String id) {
        PsMonitorPos pos = posService.getById(id);
        PsMonitorPosVo vo = new PsMonitorPosVo();
        BeanUtils.copyProperties(pos, vo);
        //获取设备安装信息
        List<Map<String, Object>> azxx = deviceMapper.getPosAzxx(id);
        //设置片区信息
        if (vo.getMonitorRangeId() != null) {
            PsMonitorRange range = rangeService.getById(vo.getMonitorRangeId());
            if (range != null) {
                vo.setSystemtype(range.getRangeType());
                vo.setMonitorRangeName(range.getMonitorRangeName());
            }
        }
        vo.setAzxx(azxx);
        return new R<>(vo);
    }

    @GetMapping("/delete")
    @ApiOperation("删除点位")
    @OperatorLog(operation = "删除点位", operatorType = OperatorType.SYSTEM)
    public R<String> delete(@RequestParam("id") String id) {
        //判断点位是否关联设备，
        List<XiotDevDevice> devices = deviceMapper.selectList(Wrappers.<XiotDevDevice>lambdaQuery().eq(XiotDevDevice::getPosId, id));
        if (devices.size() == 0) {
            posService.removeById(id);
            return new R<>(id, "删除成功");
        } else {
            return new R<>(R.FAIL, "存在绑定设备，无法删除该点位信息", id);
        }
    }

    @RequestMapping(value = "/export", method = RequestMethod.POST)
    @ApiOperation("导出点位列表")
    public void export(HttpServletResponse response, @RequestBody PsMonitorPageReqVo queryVo) throws IOException {
        List<PosExportDto> exportPos = null;
        try {
            exportPos = posService.getExportPos(queryVo);
            File file = DeviceUtils.exportPos(exportPos);
            DeviceUtils.setOutputStream(response, Files.newInputStream(file.toPath()), file.getName());
        } catch (Exception e) {
            response.setStatus(909);
            //设置contentType防止，中文返回乱码
            response.setContentType("text/html;charset=UTF-8");
            response.getOutputStream().write(JSON.toJSONBytes(new R<>(R.FAIL, "导出异常：" + e.getMessage(), exportPos)));
            log.error(e.toString());
            
        }
    }

    @RequestMapping(value = "/templates", method = RequestMethod.GET)
    @ApiOperation("获取导入点位模板")
    public void getTemplates(HttpServletResponse response) throws IOException {
        InputStream is = ResourceUtil.getResource("templates/pos-template.xlsx").openStream();
        DeviceUtils.setOutputStream(response, is, "pos-template.xlsx");
    }

    @RequestMapping(value = "/import", method = RequestMethod.POST)
    @ApiOperation("导入点位列表")
    @OperatorLog(operation = "通过excel导入设备", operatorType = OperatorType.SYSTEM)
    public R<List<PsMonitorPos>> importDevs(@RequestParam("file") MultipartFile file) throws IOException {
        List<PsMonitorPos> posList = DeviceUtils.importPos(file.getInputStream());
        if (CollectionUtil.isNotEmpty(posList)) {
            posService.saveOrUpdateBatch(posList);
            return new R<>(R.SUCCESS, "【导入】成功", posList);
        }
        return new R<>(R.FAIL, "未检测到有效数据", null);
    }
}
