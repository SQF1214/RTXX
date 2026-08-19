package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotNoticeTemplateService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeConfigDto;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeGetConfigListDto;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.mapper.system.XiotNoticeConfigMapper;
import com.goodyear.xiot.system.srv.service.XiotNoticeConfigService;
import com.goodyear.xiot.system.srv.service.XiotNoticeTemplateService;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeConfig;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeTemplate;
import com.goodyear.xiot.system.srv.web.frontend.notice.util.XiotNoticeHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 通知配置信息 service 实现类
 * </p>
 *
 * @author wanglin
 * @since 2021-02-26
 */
@Slf4j
@Service
public class XiotNoticeConfigServiceImpl extends ServiceImpl<XiotNoticeConfigMapper, XiotNoticeConfig> implements XiotNoticeConfigService {


    @Autowired // NOSONAR
    private XiotNoticeTemplateService templateService;
    @Autowired // NOSONAR
    private XiotNoticeConfigMapper noticeConfigMapper;


    @Override
    public XiotNoticeConfig getByIdFromAll(Long id) {
        return noticeConfigMapper.getByIdFromAll(id);
    }

    @Override
    public R<XiotNoticeConfigDto> addConfig(XiotNoticeConfigDto configDto) {
        try {
            XiotNoticeConfig one = getOne(Wrappers.<XiotNoticeConfig>lambdaQuery()
                    .eq(XiotNoticeConfig::getConfigName, configDto.getConfigName()),false);
            if (one!=null) {
                return new R<>(R.FAIL, "新建通知配置失败，名称已重复", null);
            }
            XiotNoticeConfig config=new XiotNoticeConfig();
            BeanCopyUtil.copyProperties(configDto,config);
            save(config);
            configDto.setId(config.getId());
        } catch (Exception e) {
            log.error("创建通知配置时发生错误，错误信息：", e);
            // 失败 rDto为null
            return new R<>(R.FAIL, "新建通知配置失败", null);
        }
        return new R<>(R.SUCCESS, "新建通知配置成功", configDto);
    }

    @Override
    public R<XiotNoticeConfigDto> configInfo(Long id, Long userId) {

        XiotNoticeConfig config = this.getOne(Wrappers.<XiotNoticeConfig>lambdaQuery()
                .eq(XiotNoticeConfig::getId, id)
                .eq(XiotNoticeConfig::getCreateUser, userId));
        XiotNoticeConfigDto dto=new XiotNoticeConfigDto();
        BeanCopyUtil.copyProperties(config,dto);

        return new R<>(R.SUCCESS, "获取通知配置成功", dto);
    }

    @Override
    public R<XiotNoticeConfigDto> deleteConfig(Long id, Long userId) {
        try {
            List<XiotNoticeTemplate> noticeTemplates = templateService.lambdaQuery()
                    .eq(XiotNoticeTemplate::getNoticeConfigId, id).list();
            if (!noticeTemplates.isEmpty()){
                return new R<>(R.FAIL, "删除通知配置失败,存在关联的通知模板", null);
            }
            boolean remove = remove(Wrappers.<XiotNoticeConfig>lambdaQuery()
                    .eq(XiotNoticeConfig::getId, id)
                    .eq(XiotNoticeConfig::getCreateUser, userId));
            if (remove) {
                return new R<>(R.SUCCESS, "删除通知配置成功", null);
            } else {
                return new R<>(R.FAIL, "删除通知配置失败", null);
            }
        } catch (Exception e) {
            log.error("创建通知配置时发生错误，错误信息：", e);
            // 失败 rDto为null
            return new R<>(R.FAIL, "删除通知配置失败", null);
        }
    }

    @Override
    public R<XiotNoticeConfigDto> modifyConfig(XiotNoticeConfigDto configDto) {
        try {
            XiotNoticeConfig one = getOne(Wrappers.<XiotNoticeConfig>lambdaQuery()
                    .ne(XiotNoticeConfig::getId,configDto.getId())
                    .eq(XiotNoticeConfig::getConfigName, configDto.getConfigName()),false);
            if (one!=null) {
                return new R<>(R.FAIL, "修改通知配置失败，名称已重复", null);
            }
            XiotNoticeConfig config=new XiotNoticeConfig();
            BeanCopyUtil.copyProperties(configDto,config);
            update(config,Wrappers.<XiotNoticeConfig>lambdaQuery()
                    .eq(XiotNoticeConfig::getId, config.getId())
                    .eq(XiotNoticeConfig::getCreateUser, BizContext.getUserId()));
            BeanCopyUtil.copyProperties(config,configDto);
        } catch (Exception e) {
            log.error("修改通知配置时发生错误，错误信息：", e);
            // 失败 rDto为null
            return new R<>(R.FAIL, "修改通知配置失败", null);
        }
        return new R<>(R.SUCCESS, "修改通知配置成功", configDto);
    }

    @Override
    public Page<XiotNoticeConfigDto> configList(Page<XiotNoticeConfig> page, XiotNoticeGetConfigListDto dto) {
        log.debug("----------------------查询通知配置列表-----------------");
       Page<XiotNoticeConfig> noticeConfigPage= this.page(page, Wrappers.<XiotNoticeConfig>lambdaQuery()
                .eq(dto.getUserId()!=null,XiotNoticeConfig::getCreateUser, dto.getUserId())
                .eq(!StringUtil.isEmpty(dto.getNoticeType()), XiotNoticeConfig::getNoticeTypeCode, dto.getNoticeType())
                .like(!StringUtil.isEmpty(dto.getKeyword()),XiotNoticeConfig::getConfigName, dto.getKeyword()));

        return XiotNoticeHelper.copyPage(noticeConfigPage,XiotNoticeConfigDto::new);
    }
}
