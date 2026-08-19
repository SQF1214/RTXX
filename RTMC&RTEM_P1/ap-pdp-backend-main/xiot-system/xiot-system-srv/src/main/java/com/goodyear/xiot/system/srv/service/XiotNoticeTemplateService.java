package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeGetTemplateListDto;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeTemplateDto;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeTemplate;


/**
 * <p>
 * 通知模板信息 service接口
 * </p>
 *
 * @author wanglin
 * @since 2021-02-26
 */
public interface XiotNoticeTemplateService extends IService<XiotNoticeTemplate> {

    XiotNoticeTemplate getByIdFromAll(Long id);

    R<XiotNoticeTemplateDto> templateInfo(Long id, Long userId);

    R<XiotNoticeTemplateDto> addTemplate(XiotNoticeTemplateDto template);

    R<XiotNoticeTemplateDto> modifyTemplate(XiotNoticeTemplateDto template);

    R deleteTemplate(Long id, Long userId);

    Page<XiotNoticeTemplateDto> templateList(Long current,Long size, XiotNoticeGetTemplateListDto dto);
}
