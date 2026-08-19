package com.goodyear.xiot.base.tsdb.http;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.goodyear.xiot.base.utils.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.util.EntityUtils;

import java.io.IOException;
import java.util.List;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/09 15:26
 */
@Slf4j
public class TsdbHttpClient {

	private static CloseableHttpClient client = TsdbHttpClientFactory.createHttpClient();

	public static <T> List<T>  doPostList(String url, Class<T> clazz, Object o){

		HttpPost httppost = new HttpPost(url);
		String str=JsonUtil.toJSON(o);
		System.out.println(str);

		httppost.setEntity(new StringEntity(str,
				ContentType.create("application/json", "UTF-8")));
//		client.getParams().setParameter(CoreConnectionPNames.CONNECTION_TIMEOUT, 300000);
//		client.
		try {
			CloseableHttpResponse httpResponse = client.execute(httppost);
			HttpEntity entity = httpResponse.getEntity();

			if (null != entity){
				String input = EntityUtils.toString(entity);

				System.out.println(input);

				return JSONArray.parseArray(input, clazz);
			}
		} catch (IOException e) {
			System.err.println(e.getMessage());
			log.error(e.toString());
			
		}

		return null;
	}

	public static <T> T doPost(String url, Class<T> clazz, Object o){

		HttpPost httppost = new HttpPost(url);

		httppost.setEntity(new StringEntity(JsonUtil.toJSON(o),
				ContentType.create("application/json", "UTF-8")));
		try {
			CloseableHttpResponse httpResponse = client.execute(httppost);
			HttpEntity entity = httpResponse.getEntity();



			if (null != entity){
				String input = EntityUtils.toString(entity);

				return JSON.parseObject(input, clazz);
			}
		} catch (IOException e) {
			System.err.println(e.getMessage());
			log.error(e.toString());
			
		}

		return null;
	}
}
