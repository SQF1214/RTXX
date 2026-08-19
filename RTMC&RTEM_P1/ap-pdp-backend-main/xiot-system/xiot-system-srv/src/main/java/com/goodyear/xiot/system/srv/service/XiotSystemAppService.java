package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemAppVo;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemApp;


import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author goodyear
 * @since 2020-08-24
 */
public interface XiotSystemAppService extends IService<XiotSystemApp> {

    Page<XiotSystemAppVo> getVoPage(Long current, Long size, String keyword);

    XiotSystemAppVo addApp(XiotSystemAppVo vo);

    XiotSystemAppVo updateApp(XiotSystemAppVo vo);

    void deleteApp(Long id);

    String getNameById(Long appId);


    boolean appValid(String appKey, String appCode);

    XiotSystemAppVo addMqttUserForApp(Long id);

    void updateCode(Long id);

    List<XiotSystemAppVo> getList();
}
