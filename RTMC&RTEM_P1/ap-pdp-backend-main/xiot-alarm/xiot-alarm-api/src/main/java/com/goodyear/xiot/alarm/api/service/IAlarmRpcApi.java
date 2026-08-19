package com.goodyear.xiot.alarm.api.service;

import com.goodyear.xiot.alarm.api.FeignInterceptor;
import org.springframework.cloud.openfeign.FeignClient;

@FeignClient(value = "xiot-alarm-srv", configuration = FeignInterceptor.class)
public interface IAlarmRpcApi {

}
