package com.goodyear.xiot.alarm.api.model.vo;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.Data;

@Data
public class XiotAlarmEnergyVo {
    @ExcelProperty(value ="序号")
    @ColumnWidth(10)
    private int serialNum ;

    @ColumnWidth(30)
    @ExcelProperty("日期")
    private String day;

    @ExcelProperty("时间")
    @ColumnWidth(30)
    private String time;

    @ExcelProperty("SKU")
    @ColumnWidth(30)
    private String sku;

    @ExcelIgnore
    private String potNumber;

    @ExcelProperty("异常能耗")
    @ColumnWidth(30)
    private String currentEnergy;

    @ExcelProperty("阀值")
    @ColumnWidth(30)
    private String avgEnergy;
}
