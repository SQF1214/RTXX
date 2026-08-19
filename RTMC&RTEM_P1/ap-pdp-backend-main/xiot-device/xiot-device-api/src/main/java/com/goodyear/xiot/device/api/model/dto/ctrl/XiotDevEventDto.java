package com.goodyear.xiot.device.api.model.dto.ctrl;

import com.alibaba.fastjson.JSONObject;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Map;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevEventDto
 * @package: com.goodyear.xiot.device.api.model.dto
 * @author: fred
 * @date: 2021/12/27 8:32
 * 接收从kafka event-post主题中返回的数据
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class XiotDevEventDto extends XiotDevCtrlDto {
    /**
     * 事件父sign
     */
    private String eventType;
    /**
     * 事件子sign和值value
     */
    private Map<String, Object> content;

    /**
     * 物模型事件sign定义
     */
    private JSONObject eventMetaData;
}
