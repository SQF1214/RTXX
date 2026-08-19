package com.goodyear.xiot.base.tsdb.bean.response;

import com.goodyear.xiot.base.tsdb.bean.request.Point;
import lombok.Data;
import lombok.ToString;

import java.util.List;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/09 15:23
 */
@Data
@ToString
public class DetailResult {

	private List<ErrorPoint> errors;

	private int failed;

	private int success;

	@Data
	@ToString
	public static class ErrorPoint{

		private Point  datapoint;

		private String error;

	}
}
