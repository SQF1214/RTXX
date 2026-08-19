package com.goodyear.xiot.base.tsdb.api;

import com.goodyear.xiot.base.tsdb.bean.request.LastQuery;
import com.goodyear.xiot.base.tsdb.bean.response.LastQueryResult;
import com.goodyear.xiot.base.tsdb.http.TsdbHttpClient;
import com.goodyear.xiot.base.tsdb.bean.request.LastQuery;
import com.goodyear.xiot.base.tsdb.bean.response.LastQueryResult;
import com.goodyear.xiot.base.tsdb.bean.response.QueryResult;
import com.goodyear.xiot.base.tsdb.http.TsdbHttpClient;

import java.util.List;

/**
 * @version: V1.0
 * @author: Fredric
 * @className: LastQueryApi
 * @packageName: com.goodyear.xiot.base.tsdb.api
 * @description: query/last接口封装
 * @data: 2020/3/29 10:26 上午
 **/
public class LastQueryApi extends BaseApi{
    private static String QUERY_URL         = "/api/query/last";

    public static List<LastQueryResult> doQueryRequest(LastQuery lastQuery){
        return TsdbHttpClient.doPostList(BASE_URI + QUERY_URL, LastQueryResult.class, lastQuery);
    }
}
