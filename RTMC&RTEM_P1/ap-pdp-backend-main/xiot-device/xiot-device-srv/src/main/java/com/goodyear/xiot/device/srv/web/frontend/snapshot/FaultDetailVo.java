package com.goodyear.xiot.device.srv.web.frontend.snapshot;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.io.Serializable;
import java.util.Date;

@Data
public class FaultDetailVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ExcelProperty("时间戳")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date dateTime ;
    @ExcelProperty("指标名称")
    private String metric;
    @ExcelProperty("值")
    private Double value; // 类型应为Double
}
