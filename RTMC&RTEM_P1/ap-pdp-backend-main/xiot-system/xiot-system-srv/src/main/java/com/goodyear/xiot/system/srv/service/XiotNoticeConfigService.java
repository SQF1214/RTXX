package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeConfigDto;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeGetConfigListDto;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeConfig;

/**
 * <p>
 * 通知配置信息 service 接口
 * </p>
 *
 * @author wanglin
 * @since 2021-02-26
 */
public interface XiotNoticeConfigService extends IService<XiotNoticeConfig> {

    XiotNoticeConfig getByIdFromAll(Long id);

    R<XiotNoticeConfigDto> addConfig(XiotNoticeConfigDto config);

    R<XiotNoticeConfigDto> configInfo(Long id, Long userId);

    R<XiotNoticeConfigDto> deleteConfig(Long id, Long userId);

    R<XiotNoticeConfigDto> modifyConfig(XiotNoticeConfigDto config);

    Page<XiotNoticeConfigDto> configList(Page<XiotNoticeConfig> page, XiotNoticeGetConfigListDto dto);
}
