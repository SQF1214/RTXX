package com.goodyear.xiot.base.tsdb.api;

import com.goodyear.xiot.base.tsdb.bean.request.Query;
import com.goodyear.xiot.base.tsdb.bean.response.QueryResult;
import com.goodyear.xiot.base.tsdb.http.TsdbHttpClient;
import com.goodyear.xiot.base.tsdb.bean.request.Query;
import com.goodyear.xiot.base.tsdb.bean.request.SubQuery;
import com.goodyear.xiot.base.tsdb.bean.response.QueryResult;
import com.goodyear.xiot.base.tsdb.constant.Aggregator;
import com.goodyear.xiot.base.tsdb.http.TsdbHttpClient;

import java.util.ArrayList;
import java.util.List;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/09 18:01
 */

public class QueryApi extends BaseApi{

	private static String QUERY_URL         = "/api/query";

	public static List<QueryResult> doQueryRequest(Query query){
		return TsdbHttpClient.doPostList(BASE_URI + QUERY_URL, QueryResult.class, query);
	}

}
