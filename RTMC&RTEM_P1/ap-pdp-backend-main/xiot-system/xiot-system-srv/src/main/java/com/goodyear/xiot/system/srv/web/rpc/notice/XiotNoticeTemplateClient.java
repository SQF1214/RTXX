package com.goodyear.xiot.system.srv.web.rpc.notice;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.srv.service.XiotNoticeTemplateService;
import com.goodyear.xiot.system.srv.web.frontend.notice.util.XiotNoticeHelper;
import com.goodyear.xiot.base.constant.XiotConstant;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.validate.ValidateInsert;
import com.goodyear.xiot.base.validate.ValidateUpdate;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeGetTemplateListDto;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeTemplateDto;
import com.goodyear.xiot.system.api.notice.rpc.INoticeTemplateRpcApi;
import com.goodyear.xiot.system.srv.service.XiotNoticeTemplateService;
import com.goodyear.xiot.system.srv.web.frontend.notice.util.XiotNoticeHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author wanglin
 * @description 通知模板Controller类
 * @data 2021/02/23
 * @menu 通知管理
 **/


@Slf4j
@RestController
public class XiotNoticeTemplateClient  implements INoticeTemplateRpcApi {
    @Autowired // NOSONAR
    private XiotNoticeTemplateService templateService;



    /**
     * @param id 要获取的配置的Id
     * @return
     */
    public R<XiotNoticeTemplateDto> templateInfo(@PathVariable("id") Long id) { // NOSONAR
        return templateService.templateInfo(id, XiotNoticeHelper.currentUserId());
    }


    /**
     * @param current 页数
     * @param size    每页数量
     * @return
     */
    public R<Page<XiotNoticeTemplateDto>> templateList(@RequestParam("current") Long current, @RequestParam("size") Long size, @RequestBody XiotNoticeGetTemplateListDto dto) {
        Page<XiotNoticeTemplateDto> templateIPage = templateService.templateList(current,size, dto);
        return new R<>(R.SUCCESS, "分页查询通知模板列表成功", templateIPage);
    }

    /**
     * @param template 要添加的配置实体类
     * @return
     */
    public R<XiotNoticeTemplateDto> addTemplate(@Validated(ValidateInsert.class) @RequestBody XiotNoticeTemplateDto template) {
        checkTemplate(template);
        return templateService.addTemplate(template);

    }

    /**
     * @param template 要修改的配置实体类
     * @return
     */
    public R<XiotNoticeTemplateDto> modifyTemplate(@Validated(ValidateUpdate.class) @RequestBody XiotNoticeTemplateDto template) {


        checkTemplate(template);
        return templateService.modifyTemplate(template);
    }

    /**
     * @param id 要获取的配置的Id
     * @return
     */
    public R deleteTemplate(@PathVariable("id") Long id) { // NOSONAR
        return templateService.deleteTemplate(id, XiotNoticeHelper.currentUserId());
    }

    private void checkTemplate(XiotNoticeTemplateDto template) {
        template.setCreateUser(XiotNoticeHelper.currentUserId());
        if (template.getNoticeType().equals(XiotConstant.DICT_VALUE_NOTICE_TYPE_SMS)) {

            if (template.getSmsTemplateCode() == null || template.getSmsTemplateCode().equals("")) {
                XiotNoticeHelper.throwParamException();
            }
            if (template.getSmsSignature() == null || template.getSmsSignature().equals("")) {
                XiotNoticeHelper.throwParamException();
            }

        } else if (template.getNoticeType().equals(XiotConstant.DICT_VALUE_NOTICE_TYPE_EMAIL)) {

            if (template.getEmileTitle() == null || template.getEmileTitle().equals("")) {
                XiotNoticeHelper.throwParamException();
            }
        }
    }
}
