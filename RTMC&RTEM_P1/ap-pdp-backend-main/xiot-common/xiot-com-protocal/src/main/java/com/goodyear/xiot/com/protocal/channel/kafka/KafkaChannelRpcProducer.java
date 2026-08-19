package com.goodyear.xiot.com.protocal.channel.kafka;



import com.alibaba.fastjson.JSON;
import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.channel.ChannelRpcProducer;
import com.goodyear.xiot.com.protocal.channel.Channels;
import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.com.protocal.message.service.ServiceCallMessage;
import com.goodyear.xiot.com.protocal.message.service.ServiceCallReplyMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.context.annotation.Scope;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Properties;
import java.util.concurrent.*;
import java.util.function.BiFunction;

/**
 * 〈功能概述〉<br>
 *  该类废弃。。。。。。。！！！！
 *
 * @className: KafkaRpcProducer
 * @package: com.goodyear.xiot.com.protocal.channel.kafka
 * @author: fred
 * @date: 2021/11/9 11:05
 */
@Slf4j
@Component
@Scope(value = "prototype")
public class KafkaChannelRpcProducer extends ChannelRpcProducer {

    private static Properties pProp = new Properties();
    private static Properties cProp = new Properties();
    private static String TOPIC_SEPERATOR = "-";


    static{
        YamlPropertiesFactoryBean ymlFactory = new YamlPropertiesFactoryBean();
        ymlFactory.setResources(new ClassPathResource("application.yml"));
        Properties properties = ymlFactory.getObject();

        pProp.put("bootstrap.servers", properties.getProperty("spring.kafka.bootstrap-servers"));
        pProp.put("key.serializer", properties.getProperty("spring.kafka.producer.key-serializer"));
        pProp.put("value.serializer", properties.getProperty("spring.kafka.producer.value-serializer"));

        cProp.put("bootstrap.servers", properties.getProperty("spring.kafka.bootstrap-servers"));
        cProp.put("key.deserializer", properties.getProperty("spring.kafka.consumer.key-deserializer"));
        cProp.put("value.deserializer", properties.getProperty("spring.kafka.consumer.value-deserializer"));
        cProp.put("auto.offset.reset", "earliest");
    }

    /*-
     * 基于kafka 通用的RPC调用机制
     * message:    发送的请求
     * callTopic:  请求topic
     * replyTopic: 返回topic
     * timeout:    超时时间
     */
    private Message doRpcCall(Message message,
                              Class c,
                              String groupId,
                              String callTopic,
                              String replyTopic,
                              Long timeout){
        /*-
         * 更新消费者组参数
         */
        pProp.setProperty("group.id", groupId);
        cProp.setProperty("group.id", groupId);

        ExecutorService exec
                = Executors.newFixedThreadPool(2);

        CompletableFuture ptask
                = CompletableFuture.runAsync(() -> {

                        Producer producer
                                = new KafkaProducer(pProp);
                        ProducerRecord<String, String> record
                                = new ProducerRecord<String, String>(callTopic, JSON.toJSONString(message));
                        producer.send(record);
                    }
                , exec);


        CompletableFuture<Object> ctask
                = CompletableFuture.supplyAsync(() -> {
                    Consumer consumer = new KafkaConsumer(cProp);
                    consumer.subscribe(Collections.singletonList(replyTopic));

                    while(true){
                        ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(100));
                        Message msg = null;
                        for (ConsumerRecord<String, String> record : records) {
                            System.err.println(record.value());
                            msg = (Message) JSON.parseObject(record.value(), c);
                            if(null != msg && msg.getMessageId().equals(message.getMessageId())){
                                return msg;
                            }
                        }
                    }
                }, exec);


        CompletableFuture result
                = ptask.thenCombine(ctask, new BiFunction() {
            @Override
            public Object apply(Object o, Object o2) {
                return o2;
            }
        });

        try {
            Message res = (Message) result.get(timeout, TimeUnit.SECONDS);
            return res;
        } catch (InterruptedException e) { // NOSONAR
            log.error(e.toString());
            
        } catch (ExecutionException e) {
            log.error(e.toString());
            
        } catch (TimeoutException e) {
            exec.shutdownNow();
            log.error(e.toString());
            
        }

        return null;
    }

    @Override
    public ServiceCallReplyMessage doServiceRpcCall(ServiceCallMessage message, Long timeout) {
        String group = StringUtils.join(Arrays.asList(message.getProductNo(), message.getDeviceNo(), message.getServiceId()), TOPIC_SEPERATOR);
        return (ServiceCallReplyMessage)doRpcCall(message, ServiceCallReplyMessage.class,
                group, Channels.SERVICE_CALL_CHANNEL, Channels.SERVICE_CALL_REPLY_CHANNEL, timeout);
    }
}
