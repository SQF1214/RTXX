package com.goodyear.xiot.base.message;

import lombok.Data;
import lombok.ToString;

import java.util.HashMap;
import java.util.Map;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/10 09:03
 */
@Data
@ToString
public class DevCtlDto {

	private String type;    //服务或者属性读写
	private String prodNo;
	private String devNo;

	//修改metric
	private String metric;
	private String value;

	//服务处理
	private String service;
	private Map<String, String> params = new HashMap<>();

}
