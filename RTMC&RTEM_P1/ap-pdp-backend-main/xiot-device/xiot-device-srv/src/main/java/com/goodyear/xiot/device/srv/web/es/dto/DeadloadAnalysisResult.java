package com.goodyear.xiot.device.srv.web.es.dto;

import lombok.Data;



import java.util.List;

@Data
public class DeadloadAnalysisResult {
    // 表格数据（指标统计）
    private TableData tableData;

    // 柱状图数据
    private List<BarChartData> barChartData;

    // 折线图数据
    private List<LineChartData> lineChartData;
}