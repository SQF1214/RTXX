package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

@Data
public class XiotDevProdModelDataMetric {
    private String modelKey;
    private Object modelValue;
    private String time;
    //private List <XiotDevProdModelDataMetric> modelList;
}
