package com.goodyear.xiot.device.srv.config.websocket;

import com.alibaba.fastjson.JSON;

import java.util.HashMap;
import java.util.Map;

/**
 * @program: xiot_platform
 * @description:用来构造socket的json
 * @author: hcy
 * @create: 2020-05-09 18:22
 */

public class WebSocketUtil {

    private static String message_type_alarm = "1";
    private static String message_type_service = "2";

    /**
     * 发生告警消息
     *
     * @param info 告警信息jsonStr
     * @return
     */
    public static String alarMsgWithInfo(String info) {
        Map map = new HashMap();
        map.put("type", message_type_alarm);
        map.put("data", info);
        return JSON.toJSONString(map);
    }

    public static String serviceAllBackMsgWithInfo(String info) {
        Map map = new HashMap();
        map.put("type", message_type_service);
        map.put("data", info);
        return JSON.toJSONString(map);
    }


}