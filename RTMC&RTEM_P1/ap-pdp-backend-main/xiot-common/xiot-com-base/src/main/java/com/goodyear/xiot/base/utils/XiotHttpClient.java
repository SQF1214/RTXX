package com.goodyear.xiot.base.utils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.goodyear.xiot.base.tsdb.http.TsdbHttpClientFactory;
import com.goodyear.xiot.base.tsdb.http.TsdbHttpClientFactory;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpEntity;
import org.apache.http.client.methods.*;
import org.apache.http.client.protocol.HttpClientContext;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.protocol.HttpContext;
import org.apache.http.util.EntityUtils;

import java.io.IOException;
import java.util.List;

@Slf4j
public class XiotHttpClient {
    private  CloseableHttpClient client;
    private HttpContext context;
    public XiotHttpClient(){
        this.client= TsdbHttpClientFactory.createHttpClient();
    }
    public XiotHttpClient(HttpClientContext context){
        this.client=TsdbHttpClientFactory.createHttpClient();
        this.context=context;
    }


    public CloseableHttpResponse doHttpRequest(String url, HttpMethod method, String entityStr,String header){
        log.info("发送http请求:"+url+",method:",method+",entry:"+entityStr);
        HttpRequestBase requestBase=null;
        switch (method){
            case Get:requestBase=new HttpGet(url);break;
            case POST:requestBase=new HttpPost(url);break;
            case PUT:requestBase=new HttpPut(url);break;
            case DELETE:requestBase=new HttpDelete(url);
        }
        if (requestBase==null){
            log.error("传入得method不正确");
        }
        log.info("http请求:"+url);
        log.info("方式:"+method);
        log.info("body:"+entityStr);
        //默认传了就是能塞得
        if (entityStr!=null){
            HttpEntityEnclosingRequestBase entityEnclosingRequestBase=(HttpEntityEnclosingRequestBase)requestBase;
            entityEnclosingRequestBase.setEntity(new StringEntity(entityStr,
                    ContentType.create("application/json", "UTF-8")));
            if(!StringUtil.isEmpty(header)){
                entityEnclosingRequestBase.setHeader("Authorization",header);
            }
        }
        try {
            CloseableHttpResponse httpResponse;
            if (context!=null){
                httpResponse=client.execute(requestBase,context);
            }else{
                httpResponse= client.execute(requestBase);
            }

           return httpResponse;

        } catch (IOException e) {
            log.error(e.toString());
            
        }
        return null;

    }

    public <T> T  castToObj(CloseableHttpResponse response, Class<T> cls){
        HttpEntity entity= response.getEntity();
        if (entity==null){
            return null;
        }
        String input = null;
        try {
            input = EntityUtils.toString(entity);
            System.out.println(input);

             return JSON.parseObject(input,cls);

        } catch (IOException e) {
            log.error(e.toString());
            
        }
        return null;
    }

    public <T> List<T>  castToObjList(CloseableHttpResponse response, Class<T> cls){
        HttpEntity entity= response.getEntity();
        if (entity==null){
            return null;
        }
        try {
            String input = EntityUtils.toString(entity);
            List<T> list= JSONArray.parseArray(input,cls);
            return list;
        } catch (IOException e) {
            log.error(e.toString());
            
        }
        return null;
    }


}