package com.goodyear.xiot.base.tsdb.http;

import org.apache.http.config.SocketConfig;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/09 15:28
 */

public class TsdbHttpClientFactory {

	private static int maxTotal = 200;
	private static int maxPerRoute = 20;
	private static int timeout = 5000;

	public static CloseableHttpClient createHttpClient(){

		PoolingHttpClientConnectionManager poolingHttpClientConnectionManager = new PoolingHttpClientConnectionManager();
		poolingHttpClientConnectionManager.setMaxTotal(maxTotal);
		poolingHttpClientConnectionManager.setDefaultMaxPerRoute(maxPerRoute);
		SocketConfig socketConfig = SocketConfig.custom().setSoTimeout(timeout).build();
		poolingHttpClientConnectionManager.setDefaultSocketConfig(socketConfig);
		return HttpClientBuilder.create()
				.setConnectionManager(poolingHttpClientConnectionManager)
				.build();
	}
}
