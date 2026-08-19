package com.goodyear.xiot.base.tsdb.api;

import com.goodyear.xiot.base.tsdb.bean.request.Point;
import com.goodyear.xiot.base.tsdb.bean.response.DetailResult;
import com.goodyear.xiot.base.tsdb.http.TsdbHttpClient;
import com.goodyear.xiot.base.tsdb.bean.request.Point;
import com.goodyear.xiot.base.tsdb.bean.response.DetailResult;
import com.goodyear.xiot.base.tsdb.http.TsdbHttpClient;

import java.util.ArrayList;
import java.util.List;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/09 15:03
 */

public class PutApi extends BaseApi {

	private static String PUT_URL = "/api/put?details";

	public static DetailResult doPutRequest(List<Point> pointList){
		return TsdbHttpClient.doPost(BASE_URI + PUT_URL, DetailResult.class, pointList);
	}


	public static void main(String[] args) {

		Point point = Point.metric("metric.model.light")
				.tag("deviceId", "0101")
				.value(System.currentTimeMillis(), "1")
				.build();

		List<Point> pointList = new ArrayList<>();
		pointList.add(point);

		DetailResult result = PutApi.doPutRequest(pointList);

		System.out.println(result);
	}

}
