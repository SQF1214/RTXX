package com.goodyear.xiot.base.tsdb.bean.response;

import lombok.Data;
import lombok.ToString;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/09 18:02
 */
@Data
@ToString
public class QueryResult {

	private String metric;

	private Map<String, String> tags;

	private List<String> aggregateTags;

	private LinkedHashMap<Long, String> dps;

}
