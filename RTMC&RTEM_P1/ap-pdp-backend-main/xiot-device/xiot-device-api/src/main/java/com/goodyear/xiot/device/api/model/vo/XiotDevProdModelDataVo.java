package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import java.util.List;

@Data
public class XiotDevProdModelDataVo   {
    private XiotDevDeviceVo xiotDevDeviceVo;

    private List<XiotDevProdModelDataMetric> modelDataMetrics;

}
