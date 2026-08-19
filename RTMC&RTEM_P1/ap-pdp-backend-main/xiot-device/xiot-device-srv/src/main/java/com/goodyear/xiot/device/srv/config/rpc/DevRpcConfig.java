package com.goodyear.xiot.device.srv.config.rpc;

import cn.hutool.core.util.IdUtil;
import com.alibaba.cloud.nacos.NacosDiscoveryProperties;
import com.goodyear.xiot.com.protocal.channel.Channels;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropSetReplyDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevSrvCallReplyDto;
import com.goodyear.xiot.device.srv.config.kafka.KafkaPropertiesConfig;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;

import javax.annotation.Resource;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

/**
 * 〈功能概述〉<br>
 *
 * @className: DevRpcConfig
 * @package: com.goodyear.xiot.device.srv.config.rpc
 * @author: fred
 * @date: 2021/12/22 15:29
 */
@Configuration
public class DevRpcConfig {
    private static final long WORKER_ID_BITS = 5L;
    // 最大支持机器节点数0~31，一共32个
    @SuppressWarnings({"PointlessBitwiseExpression", "FieldCanBeLocal"})
    private static final long MAX_WORKER_ID = -1L ^ (-1L << WORKER_ID_BITS);
    private static final long DATA_CENTER_ID_BITS = 5L;
    // 最大支持数据中心节点数0~31，一共32个
    @SuppressWarnings({"PointlessBitwiseExpression", "FieldCanBeLocal"})
    private static final long MAX_DATA_CENTER_ID = -1L ^ (-1L << DATA_CENTER_ID_BITS);
    private static final Properties C_PROP = new Properties();
    private final String groupId;
    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;
    @Value("${spring.kafka.consumer.key-deserializer}")
    private String keyDeserializer;
    @Value("${spring.kafka.consumer.value-deserializer}")
    private String valueDeserializer;
    @Resource
    private KafkaTemplate<String, String> kafkaTemplate;
    @Resource
    private KafkaPropertiesConfig kafkaProperties; // 确保这个配置类能读取到yaml配置
    public DevRpcConfig(@Value("${dev-rpc.group-id}") String groupId, @Value("${server.port}") int port) {
        long dataCenterId = IdUtil.getDataCenterId(MAX_DATA_CENTER_ID);
        long workerId = getWorkerId(dataCenterId, MAX_WORKER_ID, port);
        this.groupId = groupId + "-" + dataCenterId + "-" + workerId;
    }

    public long getWorkerId(long datacenterId, long maxWorkerId, int port) {
        String mport = "" + datacenterId + port;
        //MAC + port 的 hashcode 获取16个低位, 然后对最大的机器节点ID进行取余
        return (mport.hashCode() & 0xffff) % (maxWorkerId + 1);
    }

    @Bean
    public NacosDiscoveryProperties nacosProperties() {
        NacosDiscoveryProperties nacosDiscoveryProperties = new NacosDiscoveryProperties();
        Map<String, String> metadata = nacosDiscoveryProperties.getMetadata();
        metadata.put("dev-rpc.group-id", this.groupId);
        return nacosDiscoveryProperties;
    }


    @Bean("propertyRpc")
    public AbstractQueueRpcSupport<XiotDevPropSetReplyDto> propertyRpc() {
        confInitialize();
        AbstractQueueRpcSupport<XiotDevPropSetReplyDto> propKafkaRpc =
                new KafkaRpcSupport<XiotDevPropSetReplyDto>(5000, Channels.PROPERTY_SET_CHANNEL, Channels.PROPERTY_SET_REPLY_CHANNEL, C_PROP, kafkaTemplate) {
                };
        propKafkaRpc.init();
        return propKafkaRpc;
    }


    @Bean("serviceRpc")
    public AbstractQueueRpcSupport<XiotDevSrvCallReplyDto> serviceRpc() {
        confInitialize();
        KafkaRpcSupport<XiotDevSrvCallReplyDto> servKafkaRpc =
                new KafkaRpcSupport<XiotDevSrvCallReplyDto>(5000, Channels.SERVICE_CALL_CHANNEL, Channels.SERVICE_CALL_REPLY_CHANNEL, C_PROP, kafkaTemplate) {
                };
        servKafkaRpc.init();
        return servKafkaRpc;
    }

    private void confInitialize() {
        C_PROP.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        C_PROP.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, keyDeserializer);
        C_PROP.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, valueDeserializer);
        C_PROP.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");
        C_PROP.setProperty(ConsumerConfig.GROUP_ID_CONFIG, groupId);
//         从Spring环境读取安全配置
//        C_PROP.put(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG,
//                kafkaProperties.getProperties().get("security.protocol"));
//        C_PROP.put(SaslConfigs.SASL_MECHANISM,
//                kafkaProperties.getProperties().get("sasl.mechanism"));
//        C_PROP.put(SaslConfigs.SASL_JAAS_CONFIG,
//                kafkaProperties.getProperties().get("sasl.jaas.config"));
        // 确保 kafkaProperties 和 getProperties() 不为 null
//        if (kafkaProperties != null && kafkaProperties.getProperties() != null) {
//            // 获取 security.protocol
//            Object securityProtocol = kafkaProperties.getProperties().get("security.protocol");
//            if (securityProtocol != null) {
//                C_PROP.put(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, securityProtocol);
//            }
//
//            // 获取 sasl.mechanism
//            Object saslMechanism = kafkaProperties.getProperties().get("sasl.mechanism");
//            if (saslMechanism != null) {
//                C_PROP.put(SaslConfigs.SASL_MECHANISM, saslMechanism);
//            }
//
//            // 获取 sasl.jaas.config
//            Object saslJaasConfig = kafkaProperties.getProperties().get("sasl.jaas.config");
//            if (saslJaasConfig != null) {
//                C_PROP.put(SaslConfigs.SASL_JAAS_CONFIG, saslJaasConfig);
//            }
//        }
    }
}
