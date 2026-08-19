package com.goodyear.xiot.device.api.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import reactor.util.function.Tuple2;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class XiotDevProdModuleDataVo {
    private String metric;
    private Long timestamp;
    private Object value;
//    private Map<String, String> tags;
    /**
     * 为了前台改动量小。所以。同一属性多条记录的时候会放在这里显示
     * time:value的形式
     */
    private List<Map<String, Object>> dps;
}
