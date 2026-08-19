package com.goodyear.xiot.system.api.model.vo.notice;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * @program: xiot_platform
 * @description:获取通知模板列表
 * @author: wanglin
 * @create: 2021-03-07
 */
@Data
public class XiotNoticeGetTemplateListVo {

    private Long userId;
    private Long configId;
    private String noticeType;
    private String keyword;
    private Long tenant_id;
}
