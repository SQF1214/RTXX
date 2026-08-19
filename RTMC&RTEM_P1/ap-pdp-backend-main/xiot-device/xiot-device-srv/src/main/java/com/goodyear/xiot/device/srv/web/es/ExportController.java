package com.goodyear.xiot.device.srv.web.es;

import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.web.es.dto.*;
import com.goodyear.xiot.device.srv.util.ExcelExportUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/export")
public class ExportController {
    @Autowired //NOSONAR
    private DeadloadAnalysisController deadloadAnalysisController;
    @Autowired //NOSONAR
    private BatchNumEnergyController batchNumEnergyController;
    @Autowired //NOSONAR
    private SkuEnergyAnalysisController skuEnergyAnalysisController;
    @Autowired //NOSONAR
    private ElectricityAnalysisController electricityAnalysisController; // 新增注入

    // --- 静态常量和表头映射定义 ---
    private static final LinkedHashMap<String, String> ENERGY_PER_BATCH_ZH_HEADERS;
    private static final LinkedHashMap<String, String> ENERGY_PER_BATCH_EN_HEADERS;
    private static final LinkedHashMap<String, String> ELECTRICITY_ZH_HEADERS;
    private static final LinkedHashMap<String, String> ELECTRICITY_EN_HEADERS;
    private static final LinkedHashMap<String, String> CA_ZH_HEADERS;
    private static final LinkedHashMap<String, String> CA_EN_HEADERS;
    private static final LinkedHashMap<String, String> SKU_AGGREGATED_METRICS_ZH_HEADERS;
    private static final LinkedHashMap<String, String> SKU_AGGREGATED_METRICS_EN_HEADERS;
    private static final LinkedHashMap<String, String> SKU_AGGREGATED_BAR_ZH_HEADERS;
    private static final LinkedHashMap<String, String> SKU_AGGREGATED_BAR_EN_HEADERS;
    private static final LinkedHashMap<String, String> SKU_METRICS_ZH_HEADERS;
    private static final LinkedHashMap<String, String> SKU_METRICS_EN_HEADERS;
    private static final LinkedHashMap<String, String> SKU_LINE_ZH_HEADERS;
    private static final LinkedHashMap<String, String> SKU_LINE_EN_HEADERS;
    private static final LinkedHashMap<String, String> ELECTRICITY_ANALYSIS_ZH_HEADERS;
    private static final LinkedHashMap<String, String> ELECTRICITY_ANALYSIS_EN_HEADERS;
    private static final LinkedHashMap<String, String> DEADLOAD_ZH_HEADERS = new LinkedHashMap<>();
    private static final LinkedHashMap<String, String> DEADLOAD_EN_HEADERS = new LinkedHashMap<>();
    // 工作表名称静态常量
    private static final String SKU_AGGREGATED_METRICS_SHEET_ZH = "SKU周期统计(统计数据）";
    private static final String SKU_AGGREGATED_METRICS_SHEET_EN = "SKU Period Statistics(Statistics Data)";
    private static final String SKU_AGGREGATED_BAR_SHEET_ZH = "SKU周期统计(明细数据）";
    private static final String SKU_AGGREGATED_BAR_SHEET_EN = "SKU Period Statistics(Detailed Data)";
    private static final String DEADLOAD_TABLE_SHEET_ZH = "指标统计";
    private static final String DEADLOAD_TABLE_SHEET_EN = "Metrics Statistics";
    private static final String DEADLOAD_CHART_SHEET_ZH = "图表数据";
    private static final String DEADLOAD_CHART_SHEET_EN = "Chart Data";
    private static final String SKU_METRICS_SHEET_ZH = "SKU按锅分析（统计数据）";
    private static final String SKU_METRICS_SHEET_EN = "SKU Analysis by Batch (Statistics Data)";
    private static final String SKU_LINE_SHEET_ZH = "SKU按锅分析（明细数据）";
    private static final String SKU_LINE_SHEET_EN = "SKU Analysis by Batch (Detailed Data)";

    static {
        // 电力统计
        ELECTRICITY_ZH_HEADERS = new LinkedHashMap<>();
        ELECTRICITY_ZH_HEADERS.put("时间", "time");
        ELECTRICITY_ZH_HEADERS.put("总能耗(kwh)", "totalEnergy");
        ELECTRICITY_ZH_HEADERS.put("其他设备电表能耗(kwh)", "totalEnergy401");
        ELECTRICITY_ZH_HEADERS.put("主电机能耗(kwh)", "totalEnergy402");
        ELECTRICITY_ZH_HEADERS.put("总锅数", "batchCount");
        ELECTRICITY_ZH_HEADERS.put("锅平均能耗(kwh)", "energyPerBatch");

        ELECTRICITY_EN_HEADERS = new LinkedHashMap<>();
        ELECTRICITY_EN_HEADERS.put("Time", "time");
        ELECTRICITY_EN_HEADERS.put("Total Energy Consumption (kwh)", "totalEnergy");
        ELECTRICITY_EN_HEADERS.put("Total Electricity Meter for Other Equipment (kwh)", "totalEnergy401");
        ELECTRICITY_EN_HEADERS.put("Energy Consumption of the Main Motor(kwh)", "totalEnergy402");
        ELECTRICITY_EN_HEADERS.put("Total Number of Batch", "batchCount");
        ELECTRICITY_EN_HEADERS.put("Average Energy Consumption of the Batch(kwh)", "energyPerBatch");

        // 蒸汽统计
        ENERGY_PER_BATCH_ZH_HEADERS = new LinkedHashMap<>();
        ENERGY_PER_BATCH_ZH_HEADERS.put("时间", "time");
        ENERGY_PER_BATCH_ZH_HEADERS.put("总消耗(ton)", "totalEnergy");
        ENERGY_PER_BATCH_ZH_HEADERS.put("总锅数", "batchCount");
        ENERGY_PER_BATCH_ZH_HEADERS.put("锅平均消耗(ton)", "energyPerBatch");

        ENERGY_PER_BATCH_EN_HEADERS = new LinkedHashMap<>();
        ENERGY_PER_BATCH_EN_HEADERS.put("Time", "time");
        ENERGY_PER_BATCH_EN_HEADERS.put("Total Consumption(ton)", "totalEnergy");
        ENERGY_PER_BATCH_EN_HEADERS.put("Total Number of Batch", "batchCount");
        ENERGY_PER_BATCH_EN_HEADERS.put("Average Batch Consumption (ton)", "energyPerBatch");

        // 压缩空气统计
        CA_ZH_HEADERS = new LinkedHashMap<>();
        CA_ZH_HEADERS.put("时间", "time");
        CA_ZH_HEADERS.put("顶栓压缩空气消耗(CF)", "totalCA");
        CA_ZH_HEADERS.put("其他设备压缩空气消耗(CF)", "totalOther");
        CA_ZH_HEADERS.put("总消耗(CF)", "totalEnergy");
        CA_ZH_HEADERS.put("总锅数", "batchCount");
        CA_ZH_HEADERS.put("锅平均消耗(CF)", "energyPerBatch");

        CA_EN_HEADERS = new LinkedHashMap<>();
        CA_EN_HEADERS.put("Time", "time");
        CA_EN_HEADERS.put("Ram Compressed Air Consumption(CF)", "totalCA");
        CA_EN_HEADERS.put("Compressed Air Consumption of Other Equipment(CF)", "totalOther");
        CA_EN_HEADERS.put("Total Consumption(CF)", "totalEnergy");
        CA_EN_HEADERS.put("Total Number of Batch", "batchCount");
        CA_EN_HEADERS.put("Average Batch Consumption(CF)", "energyPerBatch");

        // SKU按锅分析（sheet1 明细数据）
        SKU_LINE_ZH_HEADERS = new LinkedHashMap<>();
        SKU_LINE_ZH_HEADERS.put("锅号", "batchNum");
        SKU_LINE_ZH_HEADERS.put("锅能耗(kwh)", "energy");
        SKU_LINE_ZH_HEADERS.put("批次号", "runNum");
        SKU_LINE_ZH_HEADERS.put("SKU名称", "sku");
        SKU_LINE_ZH_HEADERS.put("时间", "time");

        SKU_LINE_EN_HEADERS = new LinkedHashMap<>();
        SKU_LINE_EN_HEADERS.put("Batch No.", "batchNum");
        SKU_LINE_EN_HEADERS.put("Energy Consumption Per Batch(kwh)", "energy");
        SKU_LINE_EN_HEADERS.put("Batch Number", "runNum");
        SKU_LINE_EN_HEADERS.put("SKU Name", "sku");
        SKU_LINE_EN_HEADERS.put("Time", "time");

        // SKU按锅分析（sheet2 统计数据）
        SKU_METRICS_ZH_HEADERS = new LinkedHashMap<>();
        SKU_METRICS_ZH_HEADERS.put("平均能耗", "avgEnergyConsumption");
        SKU_METRICS_ZH_HEADERS.put("最大能耗", "maxEnergyConsumption");
        SKU_METRICS_ZH_HEADERS.put("最小能耗", "minEnergyConsumption");
        SKU_METRICS_ZH_HEADERS.put("总锅数", "totalBatches");

        SKU_METRICS_EN_HEADERS = new LinkedHashMap<>();
        SKU_METRICS_EN_HEADERS.put("Average Energy Consumption of the Batch(kwh)", "avgEnergyConsumption");
        SKU_METRICS_EN_HEADERS.put("Maximum Energy Consumption", "maxEnergyConsumption");
        SKU_METRICS_EN_HEADERS.put("Minimum Energy Consumption", "minEnergyConsumption");
        SKU_METRICS_EN_HEADERS.put("Total Number of Batch", "totalBatches");

        // SKU周期统计(sheet1 明细数据）
        SKU_AGGREGATED_BAR_ZH_HEADERS = new LinkedHashMap<>();
        SKU_AGGREGATED_BAR_ZH_HEADERS.put("锅数", "batchNums");
        SKU_AGGREGATED_BAR_ZH_HEADERS.put("时间", "timeUnit");
        SKU_AGGREGATED_BAR_ZH_HEADERS.put("锅平均能耗(kwh)", "averageEnergy");

        SKU_AGGREGATED_BAR_EN_HEADERS = new LinkedHashMap<>();
        SKU_AGGREGATED_BAR_EN_HEADERS.put("Batch Number", "batchNums");
        SKU_AGGREGATED_BAR_EN_HEADERS.put("Time", "timeUnit");
        SKU_AGGREGATED_BAR_EN_HEADERS.put("Average Energy Consumption of the Batch(kwh)", "averageEnergy");

        // SKU周期统计(sheet2 统计数据）
        SKU_AGGREGATED_METRICS_ZH_HEADERS = new LinkedHashMap<>();
        SKU_AGGREGATED_METRICS_ZH_HEADERS.put("平均能耗", "avgEnergyConsumption");
        SKU_AGGREGATED_METRICS_ZH_HEADERS.put("最大能耗", "maxEnergyConsumption");
        SKU_AGGREGATED_METRICS_ZH_HEADERS.put("最小能耗", "minEnergyConsumption");
        SKU_AGGREGATED_METRICS_ZH_HEADERS.put("总锅数", "totalBatches");
        SKU_AGGREGATED_METRICS_ZH_HEADERS.put("SKU", "SKU");

        SKU_AGGREGATED_METRICS_EN_HEADERS = new LinkedHashMap<>();
        SKU_AGGREGATED_METRICS_EN_HEADERS.put("Average Energy Consumption of the Batch(kwh)", "avgEnergyConsumption");
        SKU_AGGREGATED_METRICS_EN_HEADERS.put("Maximum Energy Consumption", "maxEnergyConsumption");
        SKU_AGGREGATED_METRICS_EN_HEADERS.put("Minimum Energy Consumption", "minEnergyConsumption");
        SKU_AGGREGATED_METRICS_EN_HEADERS.put("Total Number of Batch", "totalBatches");
        SKU_AGGREGATED_METRICS_EN_HEADERS.put("SKU", "SKU");

        // 通用统计 (ElectricityAnalysis)
        ELECTRICITY_ANALYSIS_ZH_HEADERS = new LinkedHashMap<>();
        ELECTRICITY_ANALYSIS_ZH_HEADERS.put("时间", "time");
        ELECTRICITY_ANALYSIS_ZH_HEADERS.put("总消耗", "value");

        ELECTRICITY_ANALYSIS_EN_HEADERS = new LinkedHashMap<>();
        ELECTRICITY_ANALYSIS_EN_HEADERS.put("Time", "time");
        ELECTRICITY_ANALYSIS_EN_HEADERS.put("Total Consumption", "value");
    }


    // --- 导出接口方法 ---
    /**
     * 导出 batchNumEnergyController energy-per-batch 的数据。
     */
    @PostMapping("/batch-num-energy-analysis/energy-per-batch")
    public ResponseEntity<byte[]> exportEnergyPerBatch(@RequestBody ElectricityQueryDTO queryDTO,
                                                       @RequestParam(required = false, defaultValue = "zh") String language) throws IOException {
        R<Map<String, Object>> response = batchNumEnergyController.getEnergyPerBatchByTime(queryDTO);
        List<Map<String, Object>> dataList = ExcelExportUtil.extractDataList(response);

        LinkedHashMap<String, String> headerMapping = "en".equalsIgnoreCase(language) ? ENERGY_PER_BATCH_EN_HEADERS : ENERGY_PER_BATCH_ZH_HEADERS;
        return ExcelExportUtil.exportToExcel(dataList, headerMapping, "每锅能耗数据");
    }
    /**
     * 导出 batchNumEnergyController electricity 的数据。
     */
    @PostMapping("/batch-num-energy-analysis/electricity")
    public ResponseEntity<byte[]> exportElectricityMetrics(@RequestBody ElectricityQueryDTO queryDTO,
                                                           @RequestParam(required = false, defaultValue = "zh") String language) throws IOException {
        R<Map<String, Object>> response = batchNumEnergyController.getCombinedElectricityMetrics(queryDTO);
        List<Map<String, Object>> dataList = ExcelExportUtil.extractDataList(response);

        LinkedHashMap<String, String> headerMapping = "en".equalsIgnoreCase(language) ? ELECTRICITY_EN_HEADERS : ELECTRICITY_ZH_HEADERS;
        if (!"15min".equals(queryDTO.getType())) {
            headerMapping.put("锅数", "batchCount");
            headerMapping.put("每锅能耗", "energyPerBatch");
        }

        return ExcelExportUtil.exportToExcel(dataList, headerMapping, "组合电量指标数据");
    }
    /**
     * 导出 batchNumEnergyController ca 的数据。
     */
    @PostMapping("/batch-num-energy-analysis/ca")
    public ResponseEntity<byte[]> exportCAMetrics(@RequestBody ElectricityQueryDTO queryDTO,
                                                  @RequestParam(required = false, defaultValue = "zh") String language) throws IOException {
        R<Map<String, Object>> response = batchNumEnergyController.getCombinedCAetrics(queryDTO);
        List<Map<String, Object>> dataList = ExcelExportUtil.extractDataList(response);

        LinkedHashMap<String, String> headerMapping = "en".equalsIgnoreCase(language) ? CA_EN_HEADERS : CA_ZH_HEADERS;
        if (!"15min".equals(queryDTO.getType())) {
            headerMapping.put("锅数", "batchCount");
            headerMapping.put("每锅能耗", "energyPerBatch");
        }

        return ExcelExportUtil.exportToExcel(dataList, headerMapping, "CA指标数据");
    }

//    @PostMapping("/sku-analysis/deadload-analysis")
//    public ResponseEntity<byte[]> exportDeadloadAnalysisCombined(@RequestBody SkuQueryDTO query,
//                                                                 @RequestParam(required = false, defaultValue = "zh") String language) throws IOException {
//        R<DeadloadAnalysisResult> response = deadloadAnalysisController.getDeadloadAnalysis(query);
//        DeadloadAnalysisResult resultObj = response.getData();
//
//        if (resultObj == null) {
//            return ResponseEntity.status(400).body("数据查询失败或为空".getBytes());
//        }
//
//        List<Map<String, Object>> barChartDataList = convertToMapList(resultObj.getBarChartData());
//        List<Map<String, Object>> lineChartDataList = convertToMapList(resultObj.getLineChartData());
//
//        List<Map<String, Object>> combinedChartDataList = new ArrayList<>();
//        combinedChartDataList.addAll(barChartDataList);
//        combinedChartDataList.addAll(lineChartDataList);
//
//        // 根据语言选择图表数据的表头和工作表名称
//        LinkedHashMap<String, String> chartDataMapping = "en".equalsIgnoreCase(language) ? DEADLOAD_EN_HEADERS : DEADLOAD_ZH_HEADERS;
//        String tableSheetName = "en".equalsIgnoreCase(language) ? DEADLOAD_TABLE_SHEET_EN : DEADLOAD_TABLE_SHEET_ZH;
//        String chartSheetName = "en".equalsIgnoreCase(language) ? DEADLOAD_CHART_SHEET_EN : DEADLOAD_CHART_SHEET_ZH;
//
//        LinkedHashMap<String, List<Map<String, Object>>> sheetsData = new LinkedHashMap<>();
//
//        List<Map<String, Object>> tableDataList = new ArrayList<>();
//        if (resultObj.getTableData() != null) {
//            tableDataList.add(convertObjectToMap(resultObj.getTableData()));
//        }
//        LinkedHashMap<String, String> tableDataMapping = new LinkedHashMap<>();
//        // TODO: 请在这里根据 DeadloadAnalysisResult 中的 TableData 类添加映射
//        sheetsData.put(tableSheetName, tableDataList);
//
//        sheetsData.put(chartSheetName, combinedChartDataList);
//
//        LinkedHashMap<String, LinkedHashMap<String, String>> mappings = new LinkedHashMap<>();
//        mappings.put(tableSheetName, tableDataMapping);
//        mappings.put(chartSheetName, chartDataMapping);
//
//        return ExcelExportUtil.exportMultipleSheetsToExcel(sheetsData, mappings, "死载分析数据");
//    }
    /**
     * 导出 skuEnergyAnalysisController time 的数据。
     */
    @PostMapping("/sku-energy-analysis/time")
    public ResponseEntity<byte[]> exportSkuAggregatedEnergy(@RequestBody SkuQueryDTO queryDTO,
                                                            @RequestParam(required = false, defaultValue = "zh") String language) throws IOException {
        R<SkuAggregatedEnergyResult> response = skuEnergyAnalysisController.getAggregatedEnergyMetrics(queryDTO);
        SkuAggregatedEnergyResult resultObj = response.getData();

        if (resultObj == null) {
            return ResponseEntity.status(400).body("数据查询失败或为空".getBytes());
        }

        // 根据语言选择工作表名称
        String metricsSheetName = "en".equalsIgnoreCase(language) ? SKU_AGGREGATED_METRICS_SHEET_EN : SKU_AGGREGATED_METRICS_SHEET_ZH;
        String barSheetName = "en".equalsIgnoreCase(language) ? SKU_AGGREGATED_BAR_SHEET_EN : SKU_AGGREGATED_BAR_SHEET_ZH;

        // 获取整体指标数据和柱状图数据
        List<Map<String, Object>> overallMetricsList = new ArrayList<>();
        if (resultObj.getOverallMetrics() != null) {
            overallMetricsList.add(ExcelExportUtil.convertObjectToMap(resultObj.getOverallMetrics()));
        }
        //  将 SkuQueryDTO 中的 compoundName 手动添加到数据列表中
        if (queryDTO.getCompoundName() != null && !queryDTO.getCompoundName().isEmpty()) {
            for (Map<String, Object> dataMap : overallMetricsList) {
                dataMap.put("SKU", queryDTO.getCompoundName());
            }
        }
        List<Map<String, Object>> barChartDataList = ExcelExportUtil.convertToMapList(resultObj.getBarChartData());

        // 根据语言选择表头映射
        LinkedHashMap<String, String> metricsHeaderMapping = "en".equalsIgnoreCase(language) ? SKU_AGGREGATED_METRICS_EN_HEADERS : SKU_AGGREGATED_METRICS_ZH_HEADERS;
        LinkedHashMap<String, String> barHeaderMapping = "en".equalsIgnoreCase(language) ? SKU_AGGREGATED_BAR_EN_HEADERS : SKU_AGGREGATED_BAR_ZH_HEADERS;

        // 准备多工作表数据和映射，使用动态的工作表名称
        LinkedHashMap<String, List<Map<String, Object>>> sheetsData = new LinkedHashMap<>();
        sheetsData.put(barSheetName, barChartDataList);
        sheetsData.put(metricsSheetName, overallMetricsList);

        LinkedHashMap<String, LinkedHashMap<String, String>> mappings = new LinkedHashMap<>();
        mappings.put(metricsSheetName, metricsHeaderMapping);
        mappings.put(barSheetName, barHeaderMapping);

        return ExcelExportUtil.exportMultipleSheetsToExcel(sheetsData, mappings, "SKU能耗时间分析");
    }
    /**
     * 导出 skuEnergyAnalysisController data 的数据。
     */
    @PostMapping("/sku-energy-analysis/data")
    public ResponseEntity<byte[]> exportSkuAnalysisData(@RequestBody SkuQueryDTO queryDTO,
                                                        @RequestParam(required = false, defaultValue = "zh") String language) throws IOException {
        R<SkuEnergyAnalysisResult> response = skuEnergyAnalysisController.getSkuEnergyAnalysis(queryDTO);
        SkuEnergyAnalysisResult resultObj = response.getData();

        if (resultObj == null) {
            return ResponseEntity.status(400).body("数据查询失败或为空".getBytes());
        }

        // 1. 获取指标数据和折线图数据
        List<Map<String, Object>> metricsDataList = new ArrayList<>();
        if (resultObj.getMetricsData() != null) {
            metricsDataList.add(ExcelExportUtil.convertObjectToMap(resultObj.getMetricsData()));
        }

        List<Map<String, Object>> lineChartDataList = ExcelExportUtil.convertToMapList(resultObj.getLineChartData());

        // 2. 根据语言选择表头映射
        LinkedHashMap<String, String> metricsHeaderMapping = "en".equalsIgnoreCase(language) ? SKU_METRICS_EN_HEADERS : SKU_METRICS_ZH_HEADERS;
        LinkedHashMap<String, String> lineHeaderMapping = "en".equalsIgnoreCase(language) ? SKU_LINE_EN_HEADERS : SKU_LINE_ZH_HEADERS;

        // 3. 根据语言选择工作表名称
        String metricsSheetName = "en".equalsIgnoreCase(language) ? SKU_METRICS_SHEET_EN : SKU_METRICS_SHEET_ZH;
        String lineSheetName = "en".equalsIgnoreCase(language) ? SKU_LINE_SHEET_EN : SKU_LINE_SHEET_ZH;

        // 4. 准备多工作表数据和映射
        LinkedHashMap<String, List<Map<String, Object>>> sheetsData = new LinkedHashMap<>();
        sheetsData.put(lineSheetName, lineChartDataList);
        sheetsData.put(metricsSheetName, metricsDataList);

        LinkedHashMap<String, LinkedHashMap<String, String>> mappings = new LinkedHashMap<>();
        mappings.put(metricsSheetName, metricsHeaderMapping);
        mappings.put(lineSheetName, lineHeaderMapping);

        // 5. 调用多工作表导出方法
        return ExcelExportUtil.exportMultipleSheetsToExcel(sheetsData, mappings, "SKU能耗数据分析");
    }

    /**
     * 导出 ElectricityAnalysisController 的数据，并动态添加单位。
     */
    @PostMapping("/electricity-analysis/time")
    public ResponseEntity<byte[]> exportCombinedElectricityMetrics(@RequestBody ElectricityQueryDTO queryDTO,
                                                                   @RequestParam(required = false, defaultValue = "zh") String language,
                                                                   @RequestParam String unit) throws IOException {
        R<Map<String, Object>> response = electricityAnalysisController.getAggregatedElectricityMetrics(queryDTO);
        List<Map<String, Object>> dataList = ExcelExportUtil.extractDataList(response);

        // 根据语言获取基础表头映射
        LinkedHashMap<String, String> baseHeaderMapping = "en".equalsIgnoreCase(language) ? ELECTRICITY_ANALYSIS_EN_HEADERS : ELECTRICITY_ANALYSIS_ZH_HEADERS;

        // 创建一个新的 LinkedHashMap 以便修改，同时保留顺序
        LinkedHashMap<String, String> dynamicHeaderMapping = new LinkedHashMap<>();
        String energyKey = "en".equalsIgnoreCase(language) ? "Total Consumption" : "总消耗";
        String newEnergyKey = energyKey + "(" + unit + ")";

        for (Map.Entry<String, String> entry : baseHeaderMapping.entrySet()) {
            String originalKey = entry.getKey();
            String originalValue = entry.getValue();
            if (originalKey.equals(energyKey)) {
                // 如果找到需要修改的键，则使用新键
                dynamicHeaderMapping.put(newEnergyKey, originalValue);
            } else {
                // 否则，保持原样
                dynamicHeaderMapping.put(originalKey, originalValue);
            }
        }

        return ExcelExportUtil.exportToExcel(dataList, dynamicHeaderMapping, "综合电量分析数据");
    }
}