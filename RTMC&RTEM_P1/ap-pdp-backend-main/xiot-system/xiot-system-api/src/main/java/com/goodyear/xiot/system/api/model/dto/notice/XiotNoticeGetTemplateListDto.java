package com.goodyear.xiot.system.api.model.dto.notice;

import lombok.Data;

/**
 * @program: xiot_platform
 * @description:获取通知模板列表
 * @author: hcy
 * @create: 2021-03-05 11:31
 */
@Data
public class XiotNoticeGetTemplateListDto {
    private Long userId;
    private Long configId;
    private String noticeType;
    private String keyword;
    private Long tenant_id;
}