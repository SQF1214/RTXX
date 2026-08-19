package com.goodyear.xiot.system.srv.web.frontend.subscribe.notice;

import com.alibaba.fastjson.JSON;
import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeDeviceService;
import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeService;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.notice.mqtt.MqttProducer;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.notice.mqtt.RejectHandler;
import com.goodyear.xiot.base.message.MetricDto;
import com.goodyear.xiot.base.utils.XiotHttpClient;
import com.goodyear.xiot.device.api.service.IDevRcpApi;
import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeDeviceService;
import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeService;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemSubscribe;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemSubscribeDevice;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.notice.mqtt.MqttProducer;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.notice.mqtt.RejectHandler;
import feign.Feign;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import feign.jackson.JacksonDecoder;
import feign.okhttp.OkHttpClient;
import io.netty.util.concurrent.DefaultThreadFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.openfeign.support.SpringMvcContract;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;


/**
 * 订阅监听kafka用
 * 发送MQTT消息
 */
@Slf4j
@Service
public class SubscribeObsService  {
     @Autowired // NOSONAR
    private MqttProducer mqttProducer;


    private Map<Long, Set<String>> devId2TopicListMap;
    //搞这个是为了处理的时候更加方便
    private Map<String, Set<Long>> topic2DevIdListMap;
    /**
     * 后台线程池
     */
    private ExecutorService executor;

    @Autowired // NOSONAR
    private XiotSystemSubscribeService subscribeService;
    @Autowired // NOSONAR
    private XiotSystemSubscribeDeviceService subscribeDeviceService;

   /* @Autowired // NOSONAR
    private SyncPublisher publisher;*/
    private boolean localComplete;

    private static XiotHttpClient httpClient=new XiotHttpClient();

    @PostConstruct
    public void readLocalData()  {
        try{
            synchronized (this){
                if (localComplete==true){
                    return;
                }
                devId2TopicListMap=new HashMap<>();
                topic2DevIdListMap=new HashMap<>();
                //获取所有激活的订阅
                List<XiotSystemSubscribe> subscribeList= subscribeService.allActiveSubscribes();
                for (XiotSystemSubscribe subscribe:subscribeList){
                    cacheSubscribe(subscribe);
                }
                this.executor= new ThreadPoolExecutor(4,20,60,
                        TimeUnit.SECONDS,new LinkedBlockingQueue<>(30),
                        new DefaultThreadFactory("mqtt-obs"),
                        new RejectHandler());
                localComplete=true;
            }
        }catch (Exception e){
            log.error("获取本地数据出错");
        }

    }
    /**
     * 设备数据上报通知
     * @param metricDto
     */
    public void noticeDeviceDataUpload(MetricDto metricDto){
        log.info("admin-数据订阅-设备数据上报"+metricDto);
        try{
            String devNo=metricDto.getDevNo();
            if (devNo!=null){
                Set<String> topicList=getTopicListByDevNo(devNo);
                //不需要通知
                if (topicList==null){
                    return;
                }
                //防止修改。copy一份
                Set<String> topicListCopied=copySet(topicList);
                //异步通知
                NoticeTask task= NoticeTask.deviceDataUploadTask(topicListCopied,JSON.toJSONString(metricDto),mqttProducer);
                executor.execute(task);
            }else {
                log.error("设备No是null");
            }
        }catch (Exception e){
            log.error("数据订阅-设备数据上报出错:"+e.getLocalizedMessage());
        }
    }


    private Set<String> getTopicListByDevNo(String devNo) {
        log.info("根据devNo.获取topicList");
        Long devId=getDevIdByDevNo(devNo);
        return devId2TopicListMap.get(devId);
    }

    private Long getDevIdByDevNo(String devNo){
        Long id = null;
     //   CloseableHttpResponse response= httpClient.doHttpRequest("/xiot-device-srv/rpc/device/dev/get", HttpMethod.Get,devNo,null);
       try {
           IDevRcpApi client = Feign.builder()
                   .client(new OkHttpClient()) // 显示指定使用OkHttpClient
                   .contract(new SpringMvcContract())
                   .requestInterceptor(new ForwardedForInterceptor())
                   .decoder(new JacksonDecoder())
                   .target(IDevRcpApi.class, "http://localhost:7008");
           id = client.getDevIdByDevNo(devNo);
       }catch (Exception e){
           log.error(e.toString());
           
       }finally {
           return id; // NOSONAR
       }

    }

    static class ForwardedForInterceptor implements RequestInterceptor {
        //写死了一个用户访问device的时候做鉴权
        @Override public void apply(RequestTemplate template) {
            template.header("user", "{userId:2,tenantId:2,authorities:[],groupIdList:[]}");
        }
    }




    private Set<String> copySet(Set<String> source){
        HashSet target=new HashSet();
        target.addAll(source);
        return target;
    }

    /**
     * 禁用订阅
     * @param subscribe
     */
    public void  disableSubscribe(XiotSystemSubscribe subscribe){
        String topic=subscribe.getTopic();
        if (topic==null){
            log.error("禁用的订阅topic为空"+subscribe);
            return;
        }
        //获得这个topic对应了哪些devNo
        Set<Long> devIdList= this.topic2DevIdListMap.get(topic);
        log.info("这个订阅里包含得设备Id:"+devIdList);
        if (devIdList==null){
            log.info("没有激活过。不需要移除");
            return;
        }
        //根据devNo去map里找到toicList删除topic
        for (Long  devId:devIdList){
            Set<String> cacheTopicList= devId2TopicListMap.get(devId);
            cacheTopicList.remove(topic);
        }
        //topic里移除
        this.topic2DevIdListMap.remove(topic);
        //其实mqtt不用动。因为那个topic就不会发了。
        log.info("移除完成");
    }

    /**
     * 新增订阅
     * @param subscribe
     */
    public void  addSubscribe(XiotSystemSubscribe subscribe){
        String topic=subscribe.getTopic();
        if (topic==null){
            log.error("新增或者启用的订阅topic为空"+subscribe);
            return;
        }
        cacheSubscribe(subscribe);
    }

    /**
     * 订阅得设备有变更
     * 简单做法把。先移除再添加好了
     * @param subscribe
     */
    public void  updateSubscribe(XiotSystemSubscribe subscribe){
        log.info("订阅设备有变更:"+subscribe);
        disableSubscribe(subscribe);
        addSubscribe(subscribe);
        log.info("变更处理完成");
    }
    /**
     * 告警上报通知
     * @param devId
     * @param msg
     */
    public void noticeEventOutput(Long devId,String msg){
        log.info("open-数据订阅-告警通知"+devId);
        try{
            if (devId!=null){
                Set<String> topicList=devId2TopicListMap.get(devId);
                //不需要通知
                if (topicList==null){
                    return;
                }
                //防止修改。copy一份
                Set<String> topicListCopied=copySet(topicList);
                //异步通知
                NoticeTask task=NoticeTask.eventOutputTask(topicListCopied,msg,mqttProducer);
                executor.execute(task);
            }else {
                log.error("设备No是null");
            }
        }catch (Exception e){
            log.error("admin-数据订阅-告警通知:"+e.getLocalizedMessage());
        }
    }


    private void  cacheSubscribe(XiotSystemSubscribe subscribe){
        //订阅里包含的设备
        List<XiotSystemSubscribeDevice> subscribeDeviceList= subscribeDeviceService.getListBySubscribeId(subscribe.getId());
        //处理设备-topicList
        Set<Long> devIdList=new HashSet<>();
        for(XiotSystemSubscribeDevice subscribeDevice:subscribeDeviceList){
            Long devId=subscribeDevice.getDevId();
//            String devNo=deviceService.devNoForDevice(subscribeDevice.getDevId());
//            if (devNo==null){
//                log.error("订阅设备的No没有获取到:"+subscribe);
//                continue;
//            }
            devIdList.add(devId);
            //devNo-topicList map处理
            Set<String> topicList=new HashSet<>();
            boolean needPut=true;
            if (devId2TopicListMap.containsKey(devId)){
                topicList=devId2TopicListMap.get(devId);
                needPut=false;
            }
            topicList.add(subscribe.getTopic());
            if (needPut){
                devId2TopicListMap.put(devId,topicList);
            }
        }
        topic2DevIdListMap.put(subscribe.getTopic(),devIdList);
    }

    /**
     * 设备数据上报通知
     * @param map
     */
    public void noticeDevieStatusCahanged(HashMap map){
        log.info("admin-数据订阅-设备数据上报"+map);
        try{
            String devNo=map.get("devNo").toString();
            if (devNo!=null){
                Set<String> topicList=getTopicListByDevNo(devNo);
                //不需要通知
                if (topicList==null){
                    log.info("");
                    return;
                }
                //防止修改。copy一份
                Set<String> topicListCopied=copySet(topicList);
                //异步通知
                NoticeTask task=NoticeTask.deviceStatusTask(topicListCopied,JSON.toJSONString(map),mqttProducer);
                executor.execute(task);
            }else {
                log.error("设备No是null");
            }
        }catch (Exception e){
            log.error("admin-数据订阅-设备数据上报出错:"+e.getLocalizedMessage());
        }
    }

    //    //通知任务
    static  class NoticeTask implements Runnable{
        private Set<String> topicSet;
        private String  jsonStr;
        private MqttProducer mqttProducer;
        private NoticeTask(Set<String> topicList,String jsonStr,MqttProducer mqttProducer){
            this.topicSet=topicList;
            this.jsonStr=jsonStr;
            this.mqttProducer=mqttProducer;
        }

        public static NoticeTask  deviceDataUploadTask(Set<String> topicList, String jsonStr,MqttProducer mqttProducer) {
            return new NoticeTask(topicList,newMsgWithKey("data",jsonStr),mqttProducer);
        }
        public static NoticeTask  eventOutputTask(Set<String> topicList, String jsonStr,MqttProducer mqttProducer) {

            return new NoticeTask(topicList,newMsgWithKey("event",jsonStr),mqttProducer);
        }
        public static NoticeTask  deviceStatusTask(Set<String> topicList, String jsonStr,MqttProducer mqttProducer) {
            return new NoticeTask(topicList,newMsgWithKey("onoffline",jsonStr),mqttProducer);
        }

        private static String newMsgWithKey(String keyValue,String data){
            Map<String,String> map=new HashMap<>();
            map.put("type",keyValue);
            map.put("data",data);
            return JSON.toJSONString(map);
        }

        @Override
        public void run(){
            for (String topic:topicSet) {
                mqttProducer.sendToMqtt(topic, jsonStr);
            }

        }
    }


}
