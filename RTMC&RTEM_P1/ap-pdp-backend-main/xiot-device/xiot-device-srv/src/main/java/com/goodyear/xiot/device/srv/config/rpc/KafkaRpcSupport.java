package com.goodyear.xiot.device.srv.config.rpc;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONException;
import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevCtrlDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropSetReplyDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevSrvCallReplyDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;

import java.lang.reflect.ParameterizedType;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;


/**
 * 〈功能概述〉<br>
 *
 * @className: KafkaRpc
 * @package: com.goodyear.xiot.device.srv.config.rpc
 * @author: fred
 * @date: 2021/12/22 15:12
 */
@Slf4j
public class KafkaRpcSupport<T extends XiotDevCtrlDto> extends AbstractQueueRpcSupport<T> {

    private final String callTopic;
    private final String replyTopic;
    private final Properties cProp;
    private final KafkaTemplate<String, String> kafkaTemplate;


    private Consumer<String, String> consumer;
    private Pattern pattern;
    //private int time = 20;
    //默认两分钟开始轮询是否有新增的topic
    private int time = 2 * 60 * 1000 / interval;
    private int count = 0;

    public KafkaRpcSupport(Integer interval, String callTopic, String replyTopic, Properties cProp, KafkaTemplate<String, String> kafkaTemplate) {
        super(interval);
        this.callTopic = callTopic;
        this.replyTopic = replyTopic;
        this.cProp = cProp;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    void queueInit() {
        consumer = new KafkaConsumer<>(cProp);
        pattern = Pattern.compile(replyTopic + "-.*");
        consumer.subscribe(pattern);
    }

    @Override
    List<T> poll() {
        ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(interval));
        count++;
        List<T> out = new ArrayList<>();

        if (count >= time) {
            log.debug("查看是否有新的topic加入订阅...pattern={}", pattern.pattern());
            Set<String> oldTopics = consumer.subscription();
            Set<String> groupTopics = consumer.listTopics().keySet().stream()
                    .filter(e -> e.startsWith(replyTopic + "-"))
                    .collect(Collectors.toSet());
            for (String topic : groupTopics) {
                if (!oldTopics.contains(topic)) {
                    log.info("发现新的topic={},加入订阅", topic);
                    consumer.subscribe(pattern);
                    ConsumerRecords<String, String> newRecords = consumer.poll(Duration.ZERO);
                    composeMsg(newRecords, out);
                    consumer.commitSync();
                    break;
                }
            }
            count -= time;
        }
        composeMsg(records, out);
        return out;
    }

    private void composeMsg(ConsumerRecords<String, String> records, List<T> out) {
        if (!records.isEmpty()) {
            Class<T> genericType = (Class<T>) ((ParameterizedType) getClass().getGenericSuperclass()).getActualTypeArguments()[0];
            records.forEach(e -> {
                try {
                    T t = JSON.parseObject(e.value(), genericType);
                    if (t != null && ((genericType == XiotDevPropSetReplyDto.class && Message.Type.MODEL_PROPERTY_SET_REPLY.name().equals(t.getType()))
                            || (genericType == XiotDevSrvCallReplyDto.class && Message.Type.MODEL_SERVICE_CALL_REPLY.name().equals(t.getType())))) {
                        out.add(t);
                    }
                } catch (JSONException ex) {
                    log.warn("kafka获取数据格式解析Json失败");
                }
            });
        }
    }

    @Override
    void put(Message message) {
        ProducerRecord<String, String> producerRecord = new ProducerRecord<>(callTopic, JSON.toJSONString(message));
        kafkaTemplate.send(producerRecord);
    }
}
