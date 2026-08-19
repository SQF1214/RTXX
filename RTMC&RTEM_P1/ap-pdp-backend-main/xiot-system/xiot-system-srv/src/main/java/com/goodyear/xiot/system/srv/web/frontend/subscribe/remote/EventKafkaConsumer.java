package com.goodyear.xiot.system.srv.web.frontend.subscribe.remote;

import com.alibaba.fastjson.JSON;
import com.goodyear.xiot.base.message.MetricDto;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.notice.SubscribeObsService;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;
import java.util.HashMap;

/**
 * @version: V1.0
 * @author: Fredric
 * @className: EventKafkaConsumer
 * @packageName: com.goodyear.xiot.admin.remote
 * @description: kafka消费者，监听事件输出
 * @data: 2020/3/25 9:57 上午
 **/
@Slf4j
@Service
public class EventKafkaConsumer {

    @Autowired // NOSONAR
    SubscribeObsService subscribeObsService;


    //0125-统一一下kafka
    @KafkaListener(topics = "gw_msg_to_plat", groupId = "xiot_system")
    public void recvKafkaMsg(ConsumerRecord<String, String> consumerRecord, Acknowledgment ack){
        log.info("admin-设备数据上报-kafka:"+consumerRecord);
        try {
            MetricDto metricDto = JSON.parseObject(consumerRecord.value(), MetricDto.class);
            subscribeObsService.noticeDeviceDataUpload(metricDto);
        }catch (Exception e){
            log.error("kafka消费出错:"+e.getLocalizedMessage());
        }finally {
            ack.acknowledge();

        }
    }
    //0125-统一一下kafka
    @KafkaListener(topics = "xiot_device_status", groupId = "xiot_system")
    public void receiveDeviceStatus(ConsumerRecord<String, String> consumerRecord, Acknowledgment ack){
        log.info("admin-设备状态变更-kafka:"+consumerRecord);
        try {
            HashMap map = JSON.parseObject(consumerRecord.value(), HashMap.class);
            subscribeObsService.noticeDevieStatusCahanged(map);
        }catch (Exception e){
            log.error("kafka消费出错:"+e.getLocalizedMessage());
        }finally {
            ack.acknowledge();
        }
    }

}
