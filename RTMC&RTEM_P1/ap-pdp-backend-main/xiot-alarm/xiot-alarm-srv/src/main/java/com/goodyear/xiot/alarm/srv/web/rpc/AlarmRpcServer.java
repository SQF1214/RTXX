package com.goodyear.xiot.alarm.srv.web.rpc;

import com.goodyear.xiot.alarm.api.service.IAlarmRpcApi;
import com.goodyear.xiot.base.controller.BaseClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/03 14:11
 */
@Transactional
@Slf4j
@RestController
@EnableConfigurationProperties(KafkaProperties.class)
public class AlarmRpcServer extends BaseClient implements IAlarmRpcApi {

}
