package com.goodyear.xiot.system.srv.web.frontend.notice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotNoticeTemplateService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.validate.ValidateInsert;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeGetTemplateListDto;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeTemplateDto;
import com.goodyear.xiot.system.api.model.vo.notice.XiotNoticeGetTemplateListVo;
import com.goodyear.xiot.system.api.model.vo.notice.XiotNoticeTemplateVo;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotNoticeTemplateService;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Optional;

/**
 * @author wanglin
 * @description 通知模板Controller类
 * @data  2021/02/23
 * @menu 通知模板管理
 **/

@RestController
@RequestMapping(value="/noticeTemplate")
@Slf4j
public class XiotNoticeTemplateController extends SystemBaseController {

    @Autowired // NOSONAR
    private XiotNoticeTemplateService templateService;

    /**
     *
     * @param current 页数
     * @param size 每页数量
     * @return
     */
    @RequestMapping(value = "/list",method = RequestMethod.POST)
    @Log("通知模板列表分页查询")
    public R<Page<XiotNoticeTemplateDto>> templateList(@RequestParam("current")Long current, @RequestParam("size")Long size, @RequestBody XiotNoticeGetTemplateListVo vo) {
        XiotNoticeGetTemplateListDto dto=copyObject(vo,XiotNoticeGetTemplateListDto::new);
        dto.setUserId(BizContext.getUserId());
        Page<XiotNoticeTemplate> page = new Page<>(current, size);
        //如果只是普通用户角色 就根据userid查询
        if(BizContext.getRoleList().contains("user")){
            dto.setUserId(BizContext.getUserId());
        }
        Page<XiotNoticeTemplateDto> res = templateService.templateList(current,size,dto);
        R<Page<XiotNoticeTemplateDto>> result= new R<>(R.SUCCESS, "分页查询通知模板列表成功", copyPage(res, XiotNoticeTemplateDto::new));
        /* Optional.ofNullable(result.getData()).map(Page::getRecords).orElse(new ArrayList<>()).forEach(t->{
            t.setRecipient(userService.decodeInfo(t.getRecipient(),t.getNoticeTypeCode()));
        });*/
        callServiceSuccess(result);
        return successRWithData(result);

    }

    /**
     *
     * @param id 要获取的模板的Id
     * @return
     */
    @GetMapping("/info/{id}")
    @Log("获取单个通知模板信息")
    public R<XiotNoticeTemplateDto> templateInfo(@PathVariable("id") Long id) {
        R<XiotNoticeTemplateDto> templateInfo = templateService.templateInfo(id,BizContext.getUserId());
       return templateInfo;
    }

    /**
     *
     * @param templateVo 要添加的模板实体类
     * @return
     */
    @PostMapping("/add")
    @Log("添加通知模板")
    public R<XiotNoticeTemplateDto> addTemplate(@Validated({ValidateInsert.class}) @RequestBody XiotNoticeTemplateVo templateVo) {
        XiotNoticeTemplateDto dto=copyObject(templateVo,XiotNoticeTemplateDto::new);
        dto.setCreateUser(BizContext.getUserId());
        return templateService.addTemplate(dto);

    }

    /**
     *
     * @param template 要修改的模板实体类
     * @return
     */
    @PostMapping("/modify")
    @Log("修改通知模板")
    public R<XiotNoticeTemplateDto> modifyTemplate( @RequestBody XiotNoticeTemplateVo template) {
        XiotNoticeTemplateDto dto=copyObject(template,XiotNoticeTemplateDto::new);
       return templateService.modifyTemplate(dto);
    }

    /**
     *
     * @param id 要获取的模板的Id
     *
     * @return
     */
    @GetMapping("/delete/{id}")
    @Log("删除通知模板")
    public R deleteTemplate(@PathVariable("id") Long id) {
        return templateService.deleteTemplate(id,BizContext.getUserId());

    }

}
