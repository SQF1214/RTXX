package com.goodyear.xiot.system.srv.web.frontend.subscribe.notice.mqtt;


import com.goodyear.xiot.device.api.service.IDevRcpApi;

import feign.Feign;
import feign.RequestInterceptor;
import feign.RequestTemplate;

import feign.jackson.JacksonDecoder;
import feign.okhttp.OkHttpClient;
import org.eclipse.paho.client.mqttv3.*;

import org.springframework.cloud.openfeign.support.SpringMvcContract;




/**
 * @program: Write
 * @description:
 * @author: hcy
 */

public class SubscribeSample {

    public static void main(String[] args) throws MqttException {
            IDevRcpApi client = Feign.builder()
                    .client(new OkHttpClient()) // 显示指定使用OkHttpClient
                    .contract(new SpringMvcContract())
                    .requestInterceptor(new ForwardedForInterceptor())
                    .decoder(new JacksonDecoder())
                    .target(IDevRcpApi.class, "http://localhost:7008");
        Long r = client.getDevIdByDevNo("b2");
         System.out.println(r);

    }

    static class ForwardedForInterceptor implements RequestInterceptor {
        @Override public void apply(RequestTemplate template) {
            template.header("user", "{userId:2,tenantId:2,authorities:[],groupIdList:[]}");
        }
    }

   /* private List<String> getRoleList(){
        List<String> roleList = roleMapper.
    }

    private List<String> getGroupIdList(){
        List<Long> groupIdList =

    }*/
}