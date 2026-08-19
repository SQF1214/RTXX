package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.exception.ErrorCodeEnum;
import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeGetTemplateListDto;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeTemplateDto;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.mapper.system.XiotNoticeTemplateMapper;
import com.goodyear.xiot.system.srv.service.XiotNoticeConfigService;
import com.goodyear.xiot.system.srv.service.XiotNoticeTemplateService;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeConfig;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeTemplate;
import com.goodyear.xiot.system.srv.web.frontend.notice.util.XiotNoticeHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Objects;


/**
 * <p>
 * 通知模板信息 service 实现类
 * </p>
 *
 * @author wanglin
 * @since 2021-02-26
 */
@Slf4j
@Service
public class XiotNoticeTemplateServiceImpl extends ServiceImpl<XiotNoticeTemplateMapper, XiotNoticeTemplate> implements XiotNoticeTemplateService {


    @Autowired // NOSONAR
    private XiotNoticeConfigService configService;
    @Autowired // NOSONAR
    XiotNoticeTemplateMapper noticeTemplateMapper;

    @Override
    public XiotNoticeTemplate getByIdFromAll(Long id) {
        return noticeTemplateMapper.getByIdFromAll(id);
    }

    @Override
    public R<XiotNoticeTemplateDto> templateInfo(Long id, Long userId) {
        XiotNoticeTemplate template = this.getOne(Wrappers.<XiotNoticeTemplate>lambdaQuery()
                .eq(XiotNoticeTemplate::getId, id)
                .eq(XiotNoticeTemplate::getCreateUser,userId));
        return new R<>(R.SUCCESS, "获取通知模板成功", XiotNoticeHelper.copyObject(template,XiotNoticeTemplateDto::new));
    }

    @Override
    public R<XiotNoticeTemplateDto> addTemplate(XiotNoticeTemplateDto templateDto) {
        try {
            XiotNoticeTemplate one = getOne(Wrappers.<XiotNoticeTemplate>lambdaQuery()
                    .eq(XiotNoticeTemplate::getTemplateName, templateDto.getTemplateName()),false);
            if (one!=null) {
                return new R<>(R.FAIL, "新建通知模板失败，名称已重复", null);
            }
            XiotNoticeConfig config = configService.getById(templateDto.getNoticeConfigId());

            if (config==null|| !config.getNoticeTypeCode().equals(templateDto.getNoticeTypeCode())) {
                throw new BusinessException(ErrorCodeEnum.NOTICE_BINDING_WRONG);
            }

            XiotNoticeTemplate template=XiotNoticeHelper.copyObject(templateDto,XiotNoticeTemplate::new);
            save(template);
            templateDto.setId(template.getId());
        } catch (BusinessException b){
            throw b;
        } catch(Exception e) {
            log.error("创建通知模板时发生错误，错误信息：", e);
            // 失败 rDto为null
            return new R<>(R.FAIL, "新建通知模板失败", null);
        }
        return new R<>(R.SUCCESS, "新建通知模板成功", templateDto);
    }

    @Override
    public R<XiotNoticeTemplateDto> modifyTemplate(XiotNoticeTemplateDto templateDto) {
        try {
            XiotNoticeTemplate one = getOne(Wrappers.<XiotNoticeTemplate>lambdaQuery()
                    .ne(XiotNoticeTemplate::getId,templateDto.getId())
                    .eq(XiotNoticeTemplate::getTemplateName, templateDto.getTemplateName()),false);
            if (one!=null) {
                return new R<>(R.FAIL, "修改通知配置失败，名称已重复", null);
            }
            XiotNoticeTemplate template=XiotNoticeHelper.copyObject(templateDto,XiotNoticeTemplate::new);
            update(template,Wrappers.<XiotNoticeTemplate>lambdaQuery()
                    .eq(XiotNoticeTemplate::getId, template.getId())
                    .eq(XiotNoticeTemplate::getCreateUser, BizContext.getUserId()));
            return new R<>(R.SUCCESS, "修改通知模板成功", XiotNoticeHelper.copyObject(template,XiotNoticeTemplateDto::new));
        } catch (Exception e) {
            log.error("修改通知模板时发生错误，错误信息：", e);
            // 失败 rDto为null
            return new R<>(R.FAIL, "修改通知模板失败", null);
        }
    }

    @Override
    public R<XiotNoticeTemplate> deleteTemplate(Long id, Long userId) {
        try {
            boolean remove = remove(Wrappers.<XiotNoticeTemplate>lambdaQuery()
                    .eq(XiotNoticeTemplate::getId, id)
                    .eq(XiotNoticeTemplate::getCreateUser,userId));
            if (remove) {
                return new R<>(R.SUCCESS, "删除通知模板成功", null);
            } else {
                return new R<>(R.FAIL, "删除通知模板失败", null);
            }
        } catch (Exception e) {
            log.error("创建通知模板时发生错误，错误信息：", e);
            // 失败 rDto为null
            return new R<>(R.FAIL, "删除通知模板失败", null);
        }
    }

    @Override
    public Page<XiotNoticeTemplateDto> templateList(Long current,Long size, XiotNoticeGetTemplateListDto dto) {
        Page<XiotNoticeTemplate> page = new Page<>(current, size);
      Page<XiotNoticeTemplate> templatePage=  this.page(page, Wrappers.<XiotNoticeTemplate>lambdaQuery()
                .eq(dto.getUserId()!=null,XiotNoticeTemplate::getCreateUser, dto.getUserId())
                .eq(!StringUtil.isEmpty(dto.getNoticeType()), XiotNoticeTemplate::getNoticeTypeCode, dto.getNoticeType())
                .eq(Objects.nonNull(dto.getConfigId()),XiotNoticeTemplate::getNoticeConfigId,dto.getConfigId())
                .like(!StringUtil.isEmpty(dto.getKeyword()), XiotNoticeTemplate::getTemplateName, dto.getKeyword()));

      return XiotNoticeHelper.copyPage(templatePage, XiotNoticeTemplateDto::new);
    }



}
