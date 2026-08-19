package com.goodyear.xiot.system.srv.web.rpc.notice;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.srv.service.XiotNoticeConfigService;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeConfig;
import com.goodyear.xiot.system.srv.web.frontend.notice.util.XiotNoticeHelper;
import com.goodyear.xiot.base.constant.XiotConstant;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.validate.ValidateUpdate;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeConfigDto;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeGetConfigListDto;
import com.goodyear.xiot.system.api.notice.rpc.INoticeConfigRpcApi;
import com.goodyear.xiot.system.srv.service.XiotNoticeConfigService;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeConfig;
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
 * @description 通知配置Controller类
 * @data 2021/02/23
 * @menu 通知管理
 **/


@Slf4j
@RestController
public class XiotNoticeConfigClient  implements INoticeConfigRpcApi {

    @Autowired // NOSONAR
    private XiotNoticeConfigService configService;


    /**
     * @param current 页数
     * @param size 每页数量
     * @return
     */
    public R<Page<XiotNoticeConfigDto>> configList(@RequestParam("current") Long current, @RequestParam("size") Long size, @RequestBody XiotNoticeGetConfigListDto dto) {

        Page<XiotNoticeConfig> page = new Page<>(current, size);
        Page<XiotNoticeConfigDto> configIPage = configService.configList(page,dto);

        return new R<>(R.SUCCESS, "分页查询通知配置列表成功", configIPage);

    }

    /**
     *
     * @param config 要添加的配置实体类
     * @return
     */
    public R<XiotNoticeConfigDto> addConfig(@RequestBody XiotNoticeConfigDto config) {
        checkConfig(config);
        return configService.addConfig(config);
    }

    /**
     *
     * @param id 要获取的配置的Id
     * @return
     */
    public R<XiotNoticeConfigDto> configInfo(@PathVariable("id") Long id) { // NOSONAR
        return configService.configInfo(id, XiotNoticeHelper.currentUserId());
    }

    /**
     *
     * @param config 要修改的配置实体类
     * @return
     */
    public R<XiotNoticeConfigDto> modifyConfig(@Validated(ValidateUpdate.class) @RequestBody XiotNoticeConfigDto config) {
        checkConfig(config);
        return configService.modifyConfig(config);
    }

    /**
     *
     * @param id 要获取的配置的Id
     * @return
     */
    public R<XiotNoticeConfigDto> deleteConfig(@PathVariable("id") Long id) { // NOSONAR
        return configService.deleteConfig(id, XiotNoticeHelper.currentUserId());
    }
    private void checkConfig(XiotNoticeConfigDto config) {
        config.setCreateUser(XiotNoticeHelper.currentUserId());//确保正确性。从token中获取userId

        if (config.getNoticeType().equals(XiotConstant.DICT_VALUE_NOTICE_TYPE_SMS)){

            if (config.getAccesskeyId()==null || config.getAccesskeyId().equals("")){
                XiotNoticeHelper.throwParamException();
            }
            if (config.getRegionId()==null || config.getRegionId().equals("")){
                XiotNoticeHelper.throwParamException();
            }
        }else if (config.getNoticeType().equals(XiotConstant.DICT_VALUE_NOTICE_TYPE_EMAIL)){

            if (config.getServerAddress()==null||config.getServerAddress().equals("")){
                XiotNoticeHelper.throwParamException();
            }
            if (config.getPort()==null){
                XiotNoticeHelper.throwParamException();
            }
            if (config.getSender()==null||config.getSender().equals("")){
                XiotNoticeHelper.throwParamException();
            }
            if (config.getUsername()==null||config.getUsername().equals("")){
                XiotNoticeHelper.throwParamException();
            }
        }
    }



}
