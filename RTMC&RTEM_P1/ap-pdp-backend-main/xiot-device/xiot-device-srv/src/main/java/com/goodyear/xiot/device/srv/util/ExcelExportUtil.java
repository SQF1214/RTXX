package com.goodyear.xiot.device.srv.util;
import com.goodyear.xiot.base.dto.R;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.beans.BeanInfo;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.*;

@Slf4j
public class ExcelExportUtil {
    /**
     * 将单个 Java 对象转换为 Map。
     */
    public static Map<String, Object> convertObjectToMap(Object obj) {
        if (obj == null) {
            return new LinkedHashMap<>();
        }
        Map<String, Object> map = new LinkedHashMap<>();
        try {
            BeanInfo beanInfo = Introspector.getBeanInfo(obj.getClass());
            PropertyDescriptor[] pds = beanInfo.getPropertyDescriptors();
            for (PropertyDescriptor pd : pds) {
                String key = pd.getName();
                if (!"class".equals(key)) {
                    Method getter = pd.getReadMethod();
                    if (getter != null) {
                        Object value = getter.invoke(obj);
                        map.put(key, value);
                    }
                }
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
        return map;
    }

    /**
     * 将列表转换为 List<Map<String, Object>>
     */
    public static List<Map<String, Object>> convertToMapList(Object dataObj) {
        List<Map<String, Object>> resultList = new ArrayList<>();
        if (dataObj instanceof List) {
            List<?> list = (List<?>) dataObj;
            for (Object item : list) {
                resultList.add(convertObjectToMap(item));
            }
        } else if (dataObj != null) {
            resultList.add(convertObjectToMap(dataObj));
        }
        return resultList;
    }

    /**
     * 从通用响应体 R<Map<String, Object>> 中提取数据列表。
     * 实际数据通常嵌套在 map 的一个特定键下，例如 "chartData"。
     *
     * @param response 包含数据的通用响应对象。
     * @return 提取出的数据列表，如果数据为空或不存在则返回空列表。
     */
    public static List<Map<String, Object>> extractDataList(R<Map<String, Object>> response) {
        if (response == null || response.getData() == null || response.getData().isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, Object> dataMap = response.getData();
        Object dataListObj = dataMap.get("chartData"); // 假设数据列表的键是 "chartData"
        if (dataListObj instanceof List) {
            return (List<Map<String, Object>>) dataListObj;
        }
        return Collections.emptyList();
    }


    /**
     * 将 List<Map<String, Object>> 数据导出为 Excel 文件。
     *
     * @param dataList     要导出的数据列表，每个 Map 代表一行
     * @param headerMapping 包含表头和数据键名映射的 LinkedHashMap
     * @param fileName     导出的文件名
     * @return 包含 Excel 文件的 ResponseEntity
     * @throws IOException 如果生成 Excel 文件失败
     */
    public static ResponseEntity<byte[]> exportToExcel(
            List<Map<String, Object>> dataList,
            LinkedHashMap<String, String> headerMapping,
            String fileName) throws IOException {

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("数据报表");

            // 创建表头
            Row headerRow = sheet.createRow(0);
            int colIdx = 0;
            for (String headerName : headerMapping.keySet()) {
                Cell cell = headerRow.createCell(colIdx++);
                cell.setCellValue(headerName);
            }

            // 填充数据行
            int rowIdx = 1;
            if (dataList != null) {
                for (Map<String, Object> dataEntry : dataList) {
                    Row row = sheet.createRow(rowIdx++);
                    colIdx = 0;
                    for (String dataKey : headerMapping.values()) {
                        Object value = dataEntry.get(dataKey);
                        Cell cell = row.createCell(colIdx++);
                        if (value instanceof Double) {
                            cell.setCellValue((Double) value);
                        } else if (value instanceof Long) {
                            cell.setCellValue((Long) value);
                        } else if (value != null) {
                            cell.setCellValue(value.toString());
                        } else {
                            cell.setCellValue("");
                        }
                    }
                }
            }
            // 使用固定列宽，确保每列内容完整显示
            int fixedWidth = 25; // 这里的数值可以根据你的业务需求进行调整，代表字符数
            for (int i = 0; i < headerMapping.size(); i++) {
                sheet.setColumnWidth(i, fixedWidth * 256);
            }
            workbook.write(out);

            // 设置响应头
            HttpHeaders httpHeaders = new HttpHeaders();
            httpHeaders.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            httpHeaders.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + ".xlsx\"");
            httpHeaders.setContentLength(out.size());

            return new ResponseEntity<>(out.toByteArray(), httpHeaders, org.springframework.http.HttpStatus.OK);
        }
    }
    /**
     * 将多个数据列表导出到 Excel 的不同工作表中。
     *
     * @param sheetsData 包含多个工作表名称和其对应数据的 Map。键为工作表名称，值为该工作表的数据列表。
     * @param mappings   包含每个工作表表头映射的 Map。键为工作表名称，值为该工作表对应的表头映射。
     * @param fileName   导出的文件名
     * @return 包含 Excel 文件的 ResponseEntity
     * @throws IOException 如果生成 Excel 文件失败
     */
    public static ResponseEntity<byte[]> exportMultipleSheetsToExcel(
            LinkedHashMap<String, List<Map<String, Object>>> sheetsData,
            LinkedHashMap<String, LinkedHashMap<String, String>> mappings,
            String fileName) throws IOException {

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            for (Map.Entry<String, List<Map<String, Object>>> entry : sheetsData.entrySet()) {
                String sheetName = entry.getKey();
                List<Map<String, Object>> dataList = entry.getValue();
                LinkedHashMap<String, String> headerMapping = mappings.get(sheetName);

                Sheet sheet = workbook.createSheet(sheetName);

                // 创建表头
                Row headerRow = sheet.createRow(0);
                int colIdx = 0;
                for (String headerName : headerMapping.keySet()) {
                    Cell cell = headerRow.createCell(colIdx++);
                    cell.setCellValue(headerName);
                }

                // 填充数据行
                int rowIdx = 1;
                if (dataList != null) {
                    for (Map<String, Object> dataEntry : dataList) {
                        Row row = sheet.createRow(rowIdx++);
                        colIdx = 0;
                        for (String dataKey : headerMapping.values()) {
                            Object value = dataEntry.get(dataKey);
                            Cell cell = row.createCell(colIdx++);
                            if (value instanceof Double) {
                                cell.setCellValue((Double) value);
                            } else if (value instanceof Long) {
                                cell.setCellValue((Long) value);
                            } else if (value != null) {
                                cell.setCellValue(value.toString());
                            } else {
                                cell.setCellValue("");
                            }
                        }
                    }
                }
                // 使用固定列宽，确保每列内容完整显示
                int fixedWidth = 20; // 这里的数值可以根据你的业务需求进行调整，代表字符数
                for (int i = 0; i < headerMapping.size(); i++) {
                    sheet.setColumnWidth(i, fixedWidth * 256);
                }
            }

            workbook.write(out);
                // 设置响应头
                HttpHeaders httpHeaders = new HttpHeaders();
                httpHeaders.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
                httpHeaders.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + ".xlsx\"");
                httpHeaders.setContentLength(out.size());

                return new ResponseEntity<>(out.toByteArray(), httpHeaders, org.springframework.http.HttpStatus.OK);
            }
        }
    }