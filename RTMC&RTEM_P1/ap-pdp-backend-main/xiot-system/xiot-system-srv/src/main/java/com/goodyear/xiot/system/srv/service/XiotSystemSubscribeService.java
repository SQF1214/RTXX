package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemSubscribeRequestVo;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemSubscribeVo;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemSubscribe;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author goodyear
 * @since 2020-08-24
 */
public interface XiotSystemSubscribeService extends IService<XiotSystemSubscribe> {

    List getListByAppId(Long id);

    Page getVoPage(Long current, Long size, XiotSystemSubscribeRequestVo keyword);


    void deleteSubscribe(Long id);

    XiotSystemSubscribeVo addSubscribe(XiotSystemSubscribeVo input);

    XiotSystemSubscribeVo updateSubscribe(XiotSystemSubscribeVo input);


    List<XiotSystemSubscribe> allActiveSubscribes();

    void changeState(Long id);
}
