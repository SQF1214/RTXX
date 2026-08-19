package com.goodyear.xiot.system.srv.web.frontend.notice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotNoticeConfigService;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.validate.ValidateInsert;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeConfigDto;
import com.goodyear.xiot.system.api.model.dto.notice.XiotNoticeGetConfigListDto;
import com.goodyear.xiot.system.api.model.vo.notice.XiotNoticeConfigVo;
import com.goodyear.xiot.system.api.model.vo.notice.XiotNoticeGetConfigListVo;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotNoticeConfigService;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * @author wanglin
 * @description 通知配置Controller类
 * @data 2021/02/23
 * @menu 通知配置管理
 **/

@RestController
@RequestMapping(value = "/noticeConfig")
@Slf4j
public class XiotNoticeConfigController extends SystemBaseController {


    @Autowired // NOSONAR
    private XiotNoticeConfigService noticeService;


    /**
     *
     * @param current 页数
     * @param size 每页数量
     * @return
     */
    @RequestMapping(value = "/list",method = RequestMethod.POST)
    @Log("通知配置列表分页查询")
    public R<Page<XiotNoticeConfigDto>> configList(@RequestParam("current")Long current, @RequestParam("size")Long size, @RequestBody XiotNoticeGetConfigListVo vo) {
        XiotNoticeGetConfigListDto dto=copyObject(vo,XiotNoticeGetConfigListDto::new);
        dto.setUserId(BizContext.getUserId());
        Page<XiotNoticeConfig> page = new Page<>(current, size);
        //如果只是普通用户角色 就根据userid查询
        if(BizContext.getRoleList().contains("user")){
            dto.setUserId(BizContext.getUserId());
        }
        Page<XiotNoticeConfigDto> res = copyPage(noticeService.configList(page,dto),XiotNoticeConfigDto::new);
        R result=new R<>(R.SUCCESS, "分页查询通知配置列表成功", res);
        callServiceSuccess(result);
        return successRWithData(result);

    }

    /**
     *
     * @param id 要获取的配置的Id
     * @return
     */
    @GetMapping("/info/{id}")
    @Log("获取单个通知配置信息")
    public R<XiotNoticeConfigDto> configInfo(@PathVariable("id") Long id) {
        return noticeService.configInfo(id,BizContext.getUserId());
    }

    /**
     *
     * @param configVo 要添加的配置实体类
     * @return
     */
    @PostMapping("/add")
    @Log("添加通知配置")
    public R<XiotNoticeConfigDto> addConfig(@Validated({ValidateInsert.class}) @RequestBody XiotNoticeConfigVo configVo) {
        XiotNoticeConfigDto dto=copyObject(configVo,XiotNoticeConfigDto::new);
        dto.setCreateUser(BizContext.getUserId());
        return noticeService.addConfig(dto);

    }

    /**
     *
     * @param config 要修改的配置实体类
     * @return
     */
    @PostMapping("/modify")
    @Log("修改通知配置")
    public R<XiotNoticeConfigDto> modifyConfig( @RequestBody XiotNoticeConfigVo config) {
        XiotNoticeConfigDto dto=copyObject(config,XiotNoticeConfigDto::new);
        return noticeService.modifyConfig(dto);
    }

    /**
     *
     * @param id 要获取的配置的Id
     *
     * @return
     */
    @GetMapping("/delete/{id}")
    @Log("删除通知配置")
    public R deleteConfig(@PathVariable("id") Long id) {
        return noticeService.deleteConfig(id,BizContext.getUserId());

    }

}
