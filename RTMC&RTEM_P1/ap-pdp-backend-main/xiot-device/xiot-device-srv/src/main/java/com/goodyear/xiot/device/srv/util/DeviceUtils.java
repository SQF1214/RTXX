package com.goodyear.xiot.device.srv.util;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import cn.hutool.poi.excel.ExcelWriter;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.srv.base.constant.HistoryEnum;
import com.goodyear.xiot.device.srv.base.dto.PosExportDto;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.DeviceExportDto;
import com.goodyear.xiot.device.api.model.dto.RangeExportDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDeviceLineDto;
import com.goodyear.xiot.device.api.model.vo.DeviceAddVo;
import com.goodyear.xiot.device.api.model.vo.DeviceHistoryResVo2;
import com.goodyear.xiot.device.srv.base.constant.HistoryEnum;
import com.goodyear.xiot.device.srv.base.dto.PosExportDto;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
import com.goodyear.xiot.device.srv.web.share.vo.DeviceHistoryShareResVo;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.CellStyle;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;


/**
 * @program: xiot_platform
 * @description:
 * @author: 余卫青
 * @create: 2020-08-20 10:49
 * 设备导入导出工具类
 */
@Slf4j
public class DeviceUtils {
    private DeviceUtils() {
        throw new IllegalStateException("该类禁止实例化");
    }

    public static void setOutputStream(HttpServletResponse response, InputStream is, String fileName) throws IOException {
        // 设置强制下载不打开  (1)
        response.setContentType("application/force-download");
        // 设置文件名  (2)
        response.addHeader("Content-Disposition", "attachment;fileName=" + fileName);
        //(3) 顺序不可变，不然会出现预览无法下载的情况
        try (BufferedInputStream bis = new BufferedInputStream(is);) {
            byte[] buff = new byte[1024];
            OutputStream os = response.getOutputStream();
            int i = 0;
            while ((i = bis.read(buff)) != -1) {
                os.write(buff, 0, i);
                os.flush();
            }
        } catch (IOException e) {
            log.error("【文件下载】失败 filename={}：{}", fileName, e.getMessage());
            response.setContentType("application/json");
            response.getOutputStream().write(JSON.toJSONBytes(new R<>(R.FAIL, "文件下载失败，系统异常", null)));
        }
        log.info("【文件下载】成功 filename={}", fileName);
    }

    /**
     * 导出设备列表
     *
     * @param list
     * @param userId
     * @return
     */
    public static File exportDevice(List<DeviceExportDto> list, Long userId) {
        String format = DateUtil.format(LocalDateTime.now(), "yyyyMMddHHmmss");
        File file = FileUtil.file(System.getProperty("user.dir") + File.separator + "export" + File.separator + format + userId + "exportDevs.xlsx");
        //通过工具类创建writer
        ExcelWriter writer = ExcelUtil.getWriter(file);

        //自定义标题别名
        writer.addHeaderAlias("id", "序号");
        writer.addHeaderAlias("devNo", "监测设备编码");
        writer.addHeaderAlias("devName", "设备名称");
        writer.addHeaderAlias("prodName", "设备类型");
        writer.addHeaderAlias("prodTypeName", "设备品类");
        writer.addHeaderAlias("assetCode", "资产编码");
        writer.addHeaderAlias("isEnabled", "激活状态");
        writer.addHeaderAlias("isLj", "是否利旧");
        writer.addHeaderAlias("jcyzList", "监测因子");
        writer.addHeaderAlias("deviceCompany", "设备生产厂家");
        writer.addHeaderAlias("deviceSeries", "监测设备系列");
        writer.addHeaderAlias("deviceModel", "监测设备型号");
        writer.addHeaderAlias("exFactoryDate", "设备出厂日期");
        writer.addHeaderAlias("deviceIccid", "设备ICCID");
        writer.addHeaderAlias("deviceOnState", "设备使用状态");
        writer.addHeaderAlias("frequency", "检测频率（min/次）");
        writer.addHeaderAlias("posId", "监测点位编码");
        writer.addHeaderAlias("posName", "监点位名称");
        writer.addHeaderAlias("monitorObj", "监测对象");
        writer.addHeaderAlias("monitorIndex", "监测指标");
        writer.addHeaderAlias("systemtype", "排水系统类型");
        writer.addHeaderAlias("streetName", "所在街镇");
        writer.addHeaderAlias("description", "监测点周边情况描述");
        writer.addHeaderAlias("lon", "经度");
        writer.addHeaderAlias("lat", "纬度");
        writer.addHeaderAlias("posX", "平面坐标X");
        writer.addHeaderAlias("posY", "平面坐标Y");
        writer.addHeaderAlias("wsLvel1", "所属排水系统");
        writer.addHeaderAlias("wsLvel2", "所属一级排水分区");
        writer.addHeaderAlias("wsLvel3", "所属二级排水分区");
        writer.addHeaderAlias("nodeCode", "物探点号");
        writer.addHeaderAlias("nodeId", "设施对象标识码");
        writer.addHeaderAlias("road", "所属道路");
        writer.addHeaderAlias("y0000z", "珠基高程修正值（m）");
        writer.addHeaderAlias("y0000h", "黄基高程修正值（m）");
        writer.addHeaderAlias("buyDate", "采购日期");
        writer.addHeaderAlias("belongDept", "权属单位");
        writer.addHeaderAlias("reportDate", "安装日期");
        writer.addHeaderAlias("reportDept", "安装单位");
        writer.addHeaderAlias("operationDept", "运维单位");
        writer.addHeaderAlias("simNum", "sim编号");
        writer.addHeaderAlias("operator", "运营商");
        writer.addHeaderAlias("loginTime", "最后上线时间");
        writer.addHeaderAlias("deviceMonitorState", "监测状态");
        writer.addHeaderAlias("createTime", "创建时间");
        writer.addHeaderAlias("username", "创建人");
        //设置列宽度
        writer.setColumnWidth(-1, 16);
        writer.setColumnWidth(0, 4);
        //设置只写出指定的header 别名
        writer.setOnlyAlias(true);
        writer.write(list, true);

        CellStyle dateTimeSc = getLocalDateTimeCellStyle(writer);
        CellStyle dateCs = writer.createCellStyle();
        dateCs.cloneStyleFrom(writer.getCellStyle());
        dateCs.setDataFormat((short) 14);
        CellStyle textCs = writer.createCellStyle();
        textCs.cloneStyleFrom(writer.getCellStyle());
        textCs.setDataFormat(writer.getWorkbook().createDataFormat().getFormat("0.000000"));
        for (int i = 1; i < list.size() + 1; i++) {
            //设置两个LocalDateTime时间格式
            Optional.of(writer.getCell(40, i)).ifPresent(e -> e.setCellStyle(dateTimeSc));
            Optional.of(writer.getCell(42, i)).ifPresent(e -> e.setCellStyle(dateTimeSc));
            //设置三个日期格式
            Optional.of(writer.getCell(12, i)).ifPresent(e -> e.setCellStyle(dateCs));
            Optional.of(writer.getCell(35, i)).ifPresent(e -> e.setCellStyle(dateCs));
            Optional.of(writer.getCell(37, i)).ifPresent(e -> e.setCellStyle(dateCs));
            //设置经度纬度为文本格式，防止只展示2位
            Optional.of(writer.getCell(23, i)).ifPresent(e -> e.setCellStyle(textCs));
            Optional.of(writer.getCell(24, i)).ifPresent(e -> e.setCellStyle(textCs));
        }

        // 关闭writer，释放内存
        writer.close();
        return file;
    }

    private static CellStyle getLocalDateTimeCellStyle(ExcelWriter writer) {
        CellStyle cellStyle = writer.createCellStyle();
        cellStyle.cloneStyleFrom(writer.getCellStyle());
        cellStyle.setDataFormat(writer.getWorkbook().createDataFormat().getFormat("yyyy-MM-dd hh:mm:ss"));
        return cellStyle;
    }

    /**
     * 导出点位列表
     *
     * @param list
     * @return
     */
    public static File exportPos(List<PosExportDto> list) {
        String format = DateUtil.format(LocalDateTime.now(), "yyyyMMddHHmmss");
        File file = FileUtil.file(System.getProperty("user.dir") + File.separator + "export" + File.separator + format + "exportPos.xlsx");
        //通过工具类创建writer
        ExcelWriter writer = ExcelUtil.getWriter(file);

        //自定义标题别名
        writer.addHeaderAlias("id", "序号");
        writer.addHeaderAlias("posId", "监测点位编码");
        writer.addHeaderAlias("posName", "监点位名称");
        writer.addHeaderAlias("monitorObj", "监测对象");
        writer.addHeaderAlias("monitorIndex", "监测指标");
        writer.addHeaderAlias("systemtype", "排水系统类型");
        writer.addHeaderAlias("streetName", "所在街镇");
        writer.addHeaderAlias("description", "监测点周边情况描述");
        writer.addHeaderAlias("lon", "经度");
        writer.addHeaderAlias("lat", "纬度");
        writer.addHeaderAlias("posX", "平面坐标X");
        writer.addHeaderAlias("posY", "平面坐标Y");
        writer.addHeaderAlias("wsLvel1", "所属排水系统");
        writer.addHeaderAlias("wsLvel2", "所属一级排水分区");
        writer.addHeaderAlias("wsLvel3", "所属二级排水分区");
        writer.addHeaderAlias("nodeCode", "物探点号");
        writer.addHeaderAlias("nodeId", "设施对象标识码");
        writer.addHeaderAlias("road", "所属道路");
        writer.addHeaderAlias("deviceSum", "监测设备数量");
        writer.addHeaderAlias("prodNames", "监测设备类型");
        writer.addHeaderAlias("y0000z", "珠基高程修正值（m）");
        writer.addHeaderAlias("y0000h", "黄基高程修正值（m）");
        writer.addHeaderAlias("createTime", "创建时间");
        writer.addHeaderAlias("username", "创建人");
        //设置列宽度
        writer.setColumnWidth(-1, 16);
        writer.setColumnWidth(0, 4);
        //设置只写出指定的header 别名
        writer.setOnlyAlias(true);
        writer.write(list, true);
        for (int i = 1; i < list.size() + 1; i++) {
            CellStyle cellStyle = getLocalDateTimeCellStyle(writer);
            Optional.of(writer.getCell(22, i)).ifPresent(e -> e.setCellStyle(cellStyle));
            //设置经度纬度为文本格式，防止只展示2位
            CellStyle cellStyle3 = writer.createCellStyle();
            cellStyle3.cloneStyleFrom(writer.getCellStyle());
            cellStyle3.setDataFormat(writer.getWorkbook().createDataFormat().getFormat("text"));
            Optional.of(writer.getCell(8, i)).ifPresent(e -> e.setCellStyle(cellStyle3));
            Optional.of(writer.getCell(9, i)).ifPresent(e -> e.setCellStyle(cellStyle3));
        }
        writer.close();
        return file;
    }

    /**
     * 导出片区列表
     *
     * @param list
     * @return
     */
    public static File exportRange(List<RangeExportDto> list) {
        String format = DateUtil.format(LocalDateTime.now(), "yyyyMMddHHmmss");
        File file = FileUtil.file(System.getProperty("user.dir") + File.separator + "export" + File.separator + format + "exportPos.xlsx");
        //通过工具类创建writer
        ExcelWriter writer = ExcelUtil.getWriter(file);
        writer.addHeaderAlias("id", "序号");
        writer.addHeaderAlias("wsLvel1", "排水系统");
        writer.addHeaderAlias("wsLvel2", "所属一级排水分区");
        writer.addHeaderAlias("wsLvel3", "所属二级排水分区");
        writer.addHeaderAlias("devNum", "设备数量");
        writer.addHeaderAlias("posNum", "点位数量");
        writer.addHeaderAlias("createTime", "创建时间");
        writer.addHeaderAlias("username", "创建人");
        //自定义标题别名
        //设置列宽度
        writer.setColumnWidth(-1, 16);
        writer.setColumnWidth(0, 4);
        //设置只写出指定的header 别名
        writer.setOnlyAlias(true);
        writer.write(list, true);
        for (int i = 1; i < list.size() + 1; i++) {
            CellStyle cellStyle = getLocalDateTimeCellStyle(writer);
            Optional.of(writer.getCell(6, i)).ifPresent(e -> e.setCellStyle(cellStyle));
        }
        writer.close();
        return file;

    }

    /**
     * 导出单个设备聚合后的数据
     *
     * @param dataList   采集数据
     * @param device     设备信息
     * @param properties 物模型定义
     * @param resVo      导出参数
     * @return
     */
    public static File exportOneDevicePropData(List<JSONObject> dataList, XiotDevDeviceDto device, List<JSONObject> properties, ExportDto resVo) {
        Map<String, List<JSONObject>> dataMap = new HashMap<>();
        dataMap.put(device.getDevNo(), dataList);
        Map<String, XiotDevDeviceDto> dtoMap = new HashMap<>();
        dtoMap.put(device.getDevNo(), device);
        Map<String, List<JSONObject>> propertiesMap = new HashMap<>();
        propertiesMap.put(device.getProdInfo().getProdNo(), properties);
        return exportMultiDevicePropData(dataMap, dtoMap, propertiesMap, resVo);
    }

    @Data
    public static class ExportDto {
        private LocalDate start;
        private LocalDate end;
        private HistoryEnum historyEnum;

        public ExportDto(LocalDate start, LocalDate end, HistoryEnum historyEnum) {
            this.start = start;
            this.end = end;
            this.historyEnum = historyEnum;
        }
    }

    public static DeviceHistoryShareResVo convertResVo(@Validated @RequestBody DeviceHistoryResVo2 resVo2, XiotDevDeviceDto dto) {
        DeviceHistoryShareResVo shareResVo = new DeviceHistoryShareResVo();
        shareResVo.setDevNos(Collections.singletonList(resVo2.getDevNo()));
        shareResVo.setStart(LocalDateTime.of(resVo2.getStart(), LocalTime.MIN));
        shareResVo.setEnd(LocalDateTime.of(resVo2.getEnd(), LocalTime.MIN).plusDays(1));
        shareResVo.setType(resVo2.getType());
        Map<String, XiotDevDeviceDto> dtoMap = new HashMap<>();
        dtoMap.put(resVo2.getDevNo(), dto);
        shareResVo.setDtoMap(dtoMap);
        shareResVo.setProdNo(resVo2.getProdNo());
        return shareResVo;
    }

    /**
     * 导出多个设备历史数据
     *
     * @param dataMap       查询出的历史数据<设备编码,采集数据>
     * @param dtoMap        包含了设备信息
     * @param resVo         时间信息
     * @param propertiesMap 物模型信息
     * @return
     */
    public static File exportMultiDevicePropData(Map<String, List<JSONObject>> dataMap, Map<String, XiotDevDeviceDto> dtoMap, Map<String, List<JSONObject>> propertiesMap, ExportDto resVo) {
        DateTimeFormatter pattern2 = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String time = resVo.getStart().format(pattern2) + "~" + resVo.getEnd().minusDays(1).format(pattern2);
        String format = DateUtil.format(LocalDateTime.now(), "yyyyMMddHHmmss");
        File file = FileUtil.file(System.getProperty("user.dir") + File.separator + "exportProp" + File.separator + format + BizContext.getUserId() + "exportProp.xlsx");
        ExcelWriter writer = ExcelUtil.getWriter(file);
        writer.merge(3, 3, 0, 1, "点位名称", false);
        writer.merge(4, 4, 0, 1, "设备编号", false);
        writer.merge(5, 5, 0, 1, "设备类型", false);
        writer.writeCellValue(0, 6, "序号");
        writer.writeCellValue(1, 6, "采样时间");
        writer.setColumnWidth(1, 18);
        Map<String, Map<String, JSONObject>> ttttmap = new TreeMap<>();
        //数据格式调整
        for (Map.Entry<String, List<JSONObject>> entry : dataMap.entrySet()) {
            List<JSONObject> value = entry.getValue();
            for (JSONObject jsonObject : value) {
                ttttmap.compute(jsonObject.getString(HisDataStorageEngine.TIME_FIELD), (k, v) -> {
                    if (v == null) {
                        Map<String, JSONObject> map = new HashMap<>();
                        map.put(entry.getKey(), jsonObject);
                        return map;
                    } else {
                        v.put(entry.getKey(), jsonObject);
                        return v;
                    }
                });
            }
        }
        // <<设备编码,sign名称>,所在列编号>
        Map<Tuple2<String, String>, Integer> indexMap = new HashMap<>();
        int j = 2;
        for (Map.Entry<String, Map<String, JSONObject>> entry : ttttmap.entrySet()) {
            Map<String, JSONObject> valueMap = entry.getValue();
            for (Map.Entry<String, JSONObject> valueEntry : valueMap.entrySet()) {
                JSONObject tttt = valueEntry.getValue();
                int gh = 0;
                XiotDevDeviceDto device = dtoMap.get(valueEntry.getKey());
                for (Map.Entry<String, Object> objectEntry : tttt.entrySet()) {
                    if (objectEntry.getKey().equals(HisDataStorageEngine.TIME_FIELD)) continue;
                    List<JSONObject> properties = propertiesMap.get(device.getProdInfo().getProdNo());
                    String unit = null;
                    for (JSONObject property : properties) {
                        if (property.getString(MetaDataConstant.MODEL_NAME).equals(objectEntry.getKey())) {
                            unit = property.getJSONObject(MetaDataConstant.PROPERTY_DATATYPE).getJSONObject(MetaDataConstant.MODEL_SPECS).getString(MetaDataConstant.MODEL_UNIT);
                            break;
                        }
                    }
                    if (unit != null) unit = "(" + unit + ")";
                    //写入属性名称+单位
                    writer.writeCellValue(j, 6, objectEntry.getKey() + (unit == null ? "" : unit));
                    writer.autoSizeColumn(j);
                    indexMap.put(Tuples.of(valueEntry.getKey(), objectEntry.getKey()), j);
                    gh++;
                    //自动伸缩单元格宽度
                    writer.setColumnWidth(j, writer.getSheet().getColumnWidth(j++) * 19 / (10 * 256));
                }
                int starRow = j - gh, endRow = j - 1;
                if (starRow < endRow) {
                    writer.merge(3, 3, j - gh, j - 1, device.getPosName(), true);
                    writer.merge(4, 4, j - gh, j - 1, device.getDevNo(), false);
                    writer.merge(5, 5, j - gh, j - 1, device.getProdInfo().getProdName(), false);
                } else {
                    writer.writeCellValue(starRow, 3, device.getPosName());
                    writer.writeCellValue(starRow, 4, device.getDevNo());
                    writer.writeCellValue(starRow, 5, device.getProdInfo().getProdName());
                }
            }
            break; // NOSONAR
        }
        writer.merge(0, 0, 0, j - 1, resVo.getHistoryEnum().getTitle(), false);
        writer.merge(1, 1, 0, j - 1, time, false);
        writer.merge(2, 2, 0, j - 1, "制表时间：" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy年MM月dd日")), false);
        int x = 1, y = 7;
        for (Map.Entry<String, Map<String, JSONObject>> entry : ttttmap.entrySet()) {
            //写入序号
            writer.writeCellValue(0, y, x);
            //写入采样时间
            writer.writeCellValue(1, y, entry.getKey());
            for (Map.Entry<String, JSONObject> valueEntry : entry.getValue().entrySet()) {
                for (Map.Entry<String, Object> tttt : valueEntry.getValue().entrySet()) {
                    if (tttt.getKey().equals(HisDataStorageEngine.TIME_FIELD)) continue;
                    //写入采集值
                    Integer column = indexMap.get(Tuples.of(valueEntry.getKey(), tttt.getKey()));
                    if (column != null) {
                        writer.writeCellValue(column, y, tttt.getValue());
                    }
                }
            }
            x++;
            y++;
        }
        // 关闭writer，释放内存
        writer.close();
        return file;
    }

    /**
     * 导入设备
     *
     * @param is
     * @param prodId
     * @return
     */
    public static List<DeviceAddVo> importDevice(InputStream is, Long prodId) {
        ExcelReader reader = ExcelUtil.getReader(is);
        reader.addHeaderAlias("设备编码(必填)", "devNo");
        reader.addHeaderAlias("设备名称(必填)", "devName");
        reader.addHeaderAlias("点位编码", "posId");
        reader.addHeaderAlias("设备型号", "deviceModel");
        reader.addHeaderAlias("设备系列", "deviceSeries");
        reader.addHeaderAlias("权属单位", "belongDept");
        reader.addHeaderAlias("运维单位", "operationDept");
        reader.addHeaderAlias("安装单位", "reportDept");
        reader.addHeaderAlias("安装日期", "reportDate");
        reader.addHeaderAlias("购买日期", "buyDate");
        reader.addHeaderAlias("设备出厂日期", "exFactoryDate");
        reader.addHeaderAlias("设备生产厂家", "deviceCompany");
        reader.addHeaderAlias("密码", "password");
        reader.addHeaderAlias("设备使用状态", "deviceOnState");
        List<XiotDeviceLineDto> devDevices = reader.readAll(XiotDeviceLineDto.class);
        List<DeviceAddVo> result = new ArrayList<>();
        for (XiotDeviceLineDto devDevice : devDevices) {
            DeviceAddVo deviceAddVo = new DeviceAddVo();
            deviceAddVo.setProdId(prodId);
            deviceAddVo.setDevName(devDevice.getDevName());
            deviceAddVo.setDevNo(devDevice.getDevNo());
            deviceAddVo.setPosId(devDevice.getPosId());
            deviceAddVo.setReportDate(devDevice.getReportDate());
            JSONObject extraFields = new JSONObject();
            extraFields.put("deviceModel", devDevice.getDeviceModel());
            extraFields.put("deviceSeries", devDevice.getDeviceSeries());
            extraFields.put("belongDept", devDevice.getBelongDept());
            extraFields.put("reportDept", devDevice.getReportDept());
            extraFields.put("operationDept", devDevice.getOperationDept());
            extraFields.put("buyDate", devDevice.getBuyDate());
            extraFields.put("exFactoryDate", devDevice.getExFactoryDate());
            extraFields.put("deviceCompany", devDevice.getDeviceCompany());
            extraFields.put("password", devDevice.getPassword());
            extraFields.put("deviceOnState", devDevice.getDeviceOnState());
            deviceAddVo.setExtraFields(extraFields.toJSONString());
            result.add(deviceAddVo);
        }
        return result;
    }

    public static List<PsMonitorPos> importPos(InputStream is) {
        ExcelReader reader = ExcelUtil.getReader(is);
        reader.addHeaderAlias("监测点位编码(必填)", "posId");
        reader.addHeaderAlias("监测点位名称(必填)", "posName");
        reader.addHeaderAlias("监测对象", "monitorObj");
        reader.addHeaderAlias("监测指标", "monitorIndex");
        reader.addHeaderAlias("所在街镇", "streetName");
        reader.addHeaderAlias("监测点周边情况描述", "description");
        reader.addHeaderAlias("经度(必填)", "lon");
        reader.addHeaderAlias("纬度(必填)", "lat");
        reader.addHeaderAlias("平面坐标X(必填)", "posX");
        reader.addHeaderAlias("平面坐标Y(必填)", "posY");
        reader.addHeaderAlias("物探点号", "nodeCode");
        reader.addHeaderAlias("设施对象标识码", "nodeId");
        reader.addHeaderAlias("所属道路", "road");
        reader.addHeaderAlias("珠基高程修正值(m)", "y0000z");
        reader.addHeaderAlias("黄基高程修正值(m)", "y0000h");
        List<PsMonitorPos> posList = reader.readAll(PsMonitorPos.class);
        for (PsMonitorPos monitorPos : posList) {
            monitorPos.setCreateBy(BizContext.getUserId());
        }
        return posList;
    }
}