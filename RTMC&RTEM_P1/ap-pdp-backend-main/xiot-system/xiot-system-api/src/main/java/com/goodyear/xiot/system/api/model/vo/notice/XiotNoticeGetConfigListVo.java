package com.goodyear.xiot.system.api.model.vo.notice;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * @program: xiot_platform
 * @description:获取通知模板列表
 * @author: hcy
 * @create: 2021-03-05 11:31
 */
@Data
public class XiotNoticeGetConfigListVo {
    private Long userId;
    private String noticeType;
    private String keyword;
    private Long tenant_id;
}