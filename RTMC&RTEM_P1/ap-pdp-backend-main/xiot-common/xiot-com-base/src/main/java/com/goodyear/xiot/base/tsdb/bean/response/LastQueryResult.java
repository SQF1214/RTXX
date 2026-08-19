package com.goodyear.xiot.base.tsdb.bean.response;

import lombok.Data;
import lombok.ToString;

import java.util.Map;

/**
 * @version: V1.0
 * @author: Fredric
 * @className: LastQueryResult
 * @packageName: com.goodyear.xiot.base.tsdb.bean.response
 * @description: lastquery的返回值
 * @data: 2020/3/29 11:14 上午
 **/
@Data
@ToString
public class LastQueryResult {

    private  String metric;

    private long timestamp;

    private String value;

    private String tsuid;

    private Map<String, String> tags;

}
