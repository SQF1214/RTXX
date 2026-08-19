package com.goodyear.xiot.base.message.ylink;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * @version: V1.0
 * @author: Fredric
 * @className: YlinkService
 * @packageName: com.goodyear.xiot.base.message.ylink
 * @description: 设备侧监听服务类控制消息
 * @data: 2020/3/20 11:04 上午
 **/
@Data
public class YlinkService {
    private String service;
    private Map<String, String> params = new HashMap<>();
}
