package com.goodyear.xiot.base.dto;

import java.util.List;
import lombok.Builder;
import lombok.Data;

/**
 * @author TT
 */
@Data
@Builder
public class AlarmInfo {

    // 告警名称
    private String title;
    // 等级
    private String level;

    private String equipment;
    private String part;
    private String subPart;

    // 报警产生时间
    private String triggerTime;
    // 报警持续时间
    private String duration;
    private String triggerCondition;
    private String threshold;

    // 恢复时间（可为空）
    private String recoveryTime;
    // 关闭时间（可为空）
    private String closeTime;

    // 处置人
    private String handler;
    // 处置确认时间
    private String handleTime;
    // 处置内容描述
    private String handleDescription;

    // 关闭人
    private String closer;
    // 关闭原因描述
    private String closeReason;
    // 处置内容描述
    private String closeDescription;
    // 批注列表
    private List<HandleComment> comments;

    // 邮件接收邮箱列表
    List<String> receivers;

    @Data
    public static class HandleComment {
        private String content;
        private String author;
        private String time;
    }
}