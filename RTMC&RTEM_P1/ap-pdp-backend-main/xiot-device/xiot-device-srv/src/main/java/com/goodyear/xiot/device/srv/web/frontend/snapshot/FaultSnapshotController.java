package com.goodyear.xiot.device.srv.web.frontend.snapshot;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.FaultSnapshot;
import com.goodyear.xiot.device.srv.entity.FaultSnapshotDetail;
import com.goodyear.xiot.device.srv.service.FaultSnapshotDetailService;
import com.goodyear.xiot.device.srv.service.FaultSnapshotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("/faultSnapshot")
public class FaultSnapshotController {
    @Autowired //NOSONAR
    private FaultSnapshotService faultSnapshotService;
    @Autowired //NOSONAR
    private FaultSnapshotDetailService faultSnapshotDetailService;
    /**
     * 获取ES数据
     */
    @PostMapping("/getDataById")
    public R getEsByDataPointId(@RequestBody FaultDetailQuery faultDetailQuery) {
        R r = new R();
        try {
            String id = faultDetailQuery.getDataPointId();
            Date startTime = faultDetailQuery.getStartTime();
            Date endTime = faultDetailQuery.getEndTime();
            List<FaultDetailVo> dataById = faultSnapshotService.getDataById(id, startTime, endTime);
            r.setCode(R.SUCCESS);
            r.setData(dataById);
            return r;
        } catch (Exception e) {
            r.setCode(R.FAIL);
            r.setData("查询ES失败: " + e.getMessage());
            return r;
        }
    }

    /**
     * 同步故障快照数据到ES
     * @param id 故障快照主键ID
     * @return 统一返回结果R
     */
    @PostMapping("/sync/{id}")
    public R syncFaultData(@PathVariable Long id) {
        R r = new R();
        try {
            faultSnapshotService.syncData(id);
            r.setCode(R.SUCCESS);
            r.setData("数据同步任务已提交，请稍后查询状态");
            return r;
        } catch (Exception e) {
            r.setCode(R.FAIL);
            r.setData("数据同步失败: " + e.getMessage());
            return r;
        }
    }
    /**
     * 新增故障快照及详情，并将状态设置为“待同步”
     * @param request 包含主表和子表数据的请求体
     * @return 统一返回结果R
     */
    @PostMapping("/add")
    public R add(@RequestBody FaultSnapshotRequest request) {
        R r = new R();
        try {
            Long l = faultSnapshotService.addSnapshotAndDetails(request);
            r.setCode(R.SUCCESS);
            r.setMsg("故障快照创建成功，等待同步");
            r.setData(l);
            return r;
        } catch (Exception e) {
            r.setCode(R.FAIL);
            r.setData("创建故障快照失败: " + e.getMessage());
            return r;
        }
    }
    @PostMapping("/updateSnapshot")
    public R update(@RequestBody FaultSnapshotRequest request) {
        R r = new R();
        try {
            FaultSnapshotRequest updated = faultSnapshotService.updateSnapshotAndDetails(request);
            r.setCode(R.SUCCESS);
            r.setMsg("故障快照更新成功");
            r.setData(updated);
            return r;
        } catch (Exception e) {
            r.setCode(R.FAIL);
            r.setData("更新故障快照失败: " + e.getMessage());
            return r;
        }
    }
    /**
     * 根据ID删除故障快照
     * @param id 主键ID
     * @return 统一返回结果R
     */
    @PostMapping("/delete/{id}")
    public R delete(@PathVariable Long id) {

        // 1. 检查是否存在子表记录
        int detailCount = faultSnapshotDetailService.count(
                Wrappers.<FaultSnapshotDetail>lambdaQuery().eq(FaultSnapshotDetail::getSnapshotId, id)
        );

        if (detailCount > 0) {
            // 2. 如果存在子表记录，返回失败提示
            R r = new R();
            r.setCode(R.FAIL); // 使用失败代码
            r.setMsg("该故障快照下绑定有 " + detailCount + " 条详情记录，请先删除子表数据。");
            return r;
        }

        // 3. 如果没有子表记录，执行主表删除操作
        boolean success = faultSnapshotService.removeById(id);

        R r = new R();
        if (success) {
            r.setCode(R.SUCCESS);
            r.setMsg("故障快照删除成功。");
        } else {
            r.setCode(R.FAIL);
            r.setMsg("删除失败，未找到对应快照或数据库操作失败。");
        }
        r.setData(success);
        return r;
    }

    /**
     * 更新故障快照
     * @param faultSnapshot 故障快照实体
     * @return 统一返回结果R
     */
    @PostMapping("/update")
    public R update(@RequestBody FaultSnapshot faultSnapshot) {
        boolean success = faultSnapshotService.updateById(faultSnapshot);
        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(success);
        return r;
    }

    /**
     * 根据ID查询故障快照
     * @param id 主键ID
     * @return 统一返回结果R
     */
    @GetMapping("/get/{id}")
    public R getById(@PathVariable Long id) {
        FaultSnapshot faultSnapshot = faultSnapshotService.getById(id);
        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(faultSnapshot);
        return r;
    }


    /**
     * 分页多条件查询故障快照列表
     *
     * @param query 查询条件，通过请求体传递
     * @return 统一返回结果R
     */
    @PostMapping("/list")
    public R<Page<FaultSnapshot>> list(@RequestBody FaultSnapshotQuery query) {
        // 创建分页对象
        Page<FaultSnapshot> page = new Page<>(query.getPageNum(), query.getPageSize());

        // 创建查询条件包装器
        QueryWrapper<FaultSnapshot> queryWrapper = new QueryWrapper<>();

        // 拼接查询条件，使用 `StringUtils.hasText` 检查字符串是否为空
        if (StringUtils.hasText(query.getArea())) {
            queryWrapper.eq("area", query.getArea());
        }
        if (StringUtils.hasText(query.getEquipmentName())) {
            queryWrapper.like("equipment_name", query.getEquipmentName());
        }
        if (StringUtils.hasText(query.getSubPartName())) {
            queryWrapper.like("sub_part_name", query.getSubPartName());
        }
        if (query.getSnapshotType() != null) {
            queryWrapper.eq("snapshot_type", query.getSnapshotType());
        }
        if (StringUtils.hasText(query.getSnapshotName())) {
            queryWrapper.like("snapshot_name", query.getSnapshotName());
        }
        queryWrapper.orderByDesc("create_Time");
        // 执行分页查询
        page = faultSnapshotService.page(page, queryWrapper);

        // 返回统一结果
        return new R<>(page);
    }

    /**
     * 前端调用：根据主表ID查询新索引的数据。后端将自动获取所有子表数据点ID
     * @param snapshotId 主表ID
     * @return 统一返回结果R，包含ES数据列表
     */
    @GetMapping("/queryFaultDetailData/{snapshotId}")
    public R queryFaultDetailData(@PathVariable Long snapshotId) {
        try {
            // 1. 获取所有子表元数据
            List<FaultSnapshotDetail> details = faultSnapshotDetailService.list(
                    Wrappers.<FaultSnapshotDetail>lambdaQuery().eq(FaultSnapshotDetail::getSnapshotId, snapshotId)
            );

            if (details.isEmpty()) {
                R r = new R();
                r.setCode(R.SUCCESS);
                r.setData(new ArrayList<FaultDetailsDto>()); // 返回空的列表
                r.setMsg("快照详情记录为空");
                return r;
            }

            // 2. 调用服务获取所有ES数据点列表 (已合并并排序)
            List<FaultDetailVo> allDetails = faultSnapshotService.queryDataBySnapshotId(snapshotId);

            // 3. 将元数据（details）转换为 Map，便于按 dataPointId 查找
            Map<String, FaultSnapshotDetail> detailMap = details.stream()
                    .collect(Collectors.toMap(
                            FaultSnapshotDetail::getDataPointId,
                            detail -> detail,
                            (existing, replacement) -> existing // 处理重复键，保留第一个
                    ));

            // 4. 对ES数据进行分组：以 metric (dataPointId) 为键进行分组
            Map<String, List<FaultDetailVo>> groupedData = allDetails.stream()
                    .collect(Collectors.groupingBy(FaultDetailVo::getMetric));

            // 5. 封装最终结果 List<FaultDetailsDto>
            List<FaultDetailsDto> resultList = new ArrayList<>();

            // 遍历所有元数据，确保每个元数据都有对应的DTO
            for (FaultSnapshotDetail detail : details) {
                String dataPointId = detail.getDataPointId();

                // 获取对应的ES数据，如果不存在则为空列表
                List<FaultDetailVo> dataList = groupedData.getOrDefault(dataPointId, new ArrayList<>());

                FaultDetailsDto dto = new FaultDetailsDto();
                dto.setData(dataList);  // 设置数据列表（可能为空）
                dto.setDetail(detail);  // 设置元数据

                resultList.add(dto);
            }

            R r = new R();
            r.setCode(R.SUCCESS);
            r.setData(resultList); // 返回 List<FaultDetailsDto>
            return r;

        } catch (Exception e) {
            // 捕捉并返回查询失败信息
            R r = new R();
            r.setCode(R.FAIL);
            r.setMsg("查询ES数据失败: " + e.getMessage());
            return r;
        }
    }
    /**
     * 导出多个CSV文件并打包成ZIP
     * @param snapshotId 主表ID
     * @param response HTTP响应
     */
//    @GetMapping("/exportMultipleCsv/{snapshotId}")
//    public void exportMultipleCsv(@PathVariable Long snapshotId, HttpServletResponse response) throws IOException {
//        String zipFileName = "fault_data_snapshot_" + snapshotId + ".zip";
//        response.setContentType("application/zip");
//        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(zipFileName, "UTF-8"));
//
//        try (ZipOutputStream zos = new ZipOutputStream(response.getOutputStream())) {
//            List<FaultSnapshotDetail> details = faultSnapshotDetailService.list(
//                    Wrappers.<FaultSnapshotDetail>lambdaQuery().eq(FaultSnapshotDetail::getSnapshotId, snapshotId)
//            );
//
//            for (FaultSnapshotDetail detail : details) {
//                String dataPointId = detail.getDataPointId();
//                // 1. 调用使用了 scroll 的查询方法，确保获取所有数据
//                List<FaultDetailVo> data = faultSnapshotService.queryDataForSingleDataPoint(snapshotId, dataPointId);
//
//                if (!data.isEmpty()) {
//                    // 2. 为当前dataPointId创建一个CSV文件
//                    String csvFileName = "data_" + dataPointId + ".csv";
//                    ZipEntry zipEntry = new ZipEntry(csvFileName);
//                    zos.putNextEntry(zipEntry);
//
//                    // 3. 将数据写入ZIP文件中的CSV文件
//                    // 这里我们使用 ByteArrayOutputStream 作为中间缓冲区
//                    try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
//                        EasyExcel.write(baos, FaultDetailVo.class).sheet().doWrite(data);
//                        zos.write(baos.toByteArray());
//                    }
//
//                    zos.closeEntry();
//                }
//            }
//        } catch (Exception e) {
//            // 在流未提交时处理异常
//            response.reset();
//            response.setContentType("text/plain;charset=UTF-8");
//            response.getWriter().write("导出失败: " + e.getMessage());
//            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
//        }
//    }
    @GetMapping("/exportMultipleCsv/{snapshotId}")
    public void exportMultipleCsv(@PathVariable Long snapshotId, HttpServletResponse response) throws IOException {
        String zipFileName = "fault_data_snapshot_" + snapshotId + ".zip";
        response.setContentType("application/zip");
        response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(zipFileName, "UTF-8"));

        try (ZipOutputStream zos = new ZipOutputStream(response.getOutputStream())) {
            List<FaultSnapshotDetail> details = faultSnapshotDetailService.list(
                    Wrappers.<FaultSnapshotDetail>lambdaQuery().eq(FaultSnapshotDetail::getSnapshotId, snapshotId)
            );

            for (FaultSnapshotDetail detail : details) {
                String dataPointId = detail.getDataPointId();
                List<FaultDetailVo> data = faultSnapshotService.queryDataForSingleDataPoint(snapshotId, dataPointId);
                Long snapshotId1 = detail.getSnapshotId();
                FaultSnapshot byId = faultSnapshotService.getById(snapshotId1);
                String alarm;
                if (byId.getAlarmLogId()!=null) {
                    alarm = byId.getAlarmLogId() +"_";
                }else {
                    alarm = "";
                }
                if (!data.isEmpty()) {
                    String csvFileName = alarm + dataPointId + ".csv";
                    ZipEntry zipEntry = new ZipEntry(csvFileName);
                    zos.putNextEntry(zipEntry);

                    // 创建临时文件写入CSV
                    File tempFile = File.createTempFile("temp_", ".csv"); //NOSONAR
                    try {
                        // 配置EasyExcel写入CSV格式
                        EasyExcel.write(tempFile, FaultDetailVo.class)
                                .excelType(ExcelTypeEnum.CSV)
                                .sheet("Sheet1")  // 直接使用sheet名称
                                .doWrite(data);

                        // 读取临时文件内容，添加UTF-8 BOM后写入ZIP流
                        byte[] fileContent = Files.readAllBytes(tempFile.toPath());

                        // 写入UTF-8 BOM
                        zos.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
                        // 写入文件内容
                        zos.write(fileContent);

                    } finally {
                        // 清理临时文件
                        if (tempFile.exists()) {
                            tempFile.delete(); //NOSONAR
                        }
                    }

                    zos.closeEntry();
                }
            }
        } catch (Exception e) {
            response.reset();
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write("导出失败: " + e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }
}
