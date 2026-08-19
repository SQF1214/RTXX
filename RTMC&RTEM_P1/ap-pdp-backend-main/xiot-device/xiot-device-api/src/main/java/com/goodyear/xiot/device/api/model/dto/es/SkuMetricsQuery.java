package com.goodyear.xiot.device.api.model.dto.es;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * ES查询参数封装类
 * @author goodyear
 */
@Data
@Accessors(chain = true)
@NoArgsConstructor
public class SkuMetricsQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 开始时间
     */
    private Long fromTime;

    /**
     * 结束时间
     */
    private Long toTime;

    /**
     * SKU
     */
    private String sku;

    /**
     * 锅号
     */
    private String potNumber;

    /**
     * 查询条数，分页用
     */
    private Integer size;

    /**
     * 从第几条开始，分页用
     */
    private Integer from;

    /**
     * 排序字段
     */
    private String orderBy;

    /**
     * 排序方式
     */
    private String order;

    /**
     * 过滤条件
     */
    private Map<String, Object> filter;

    // 如果需要更复杂的查询，可以添加其他字段，例如：
    private List<String> skus;
}