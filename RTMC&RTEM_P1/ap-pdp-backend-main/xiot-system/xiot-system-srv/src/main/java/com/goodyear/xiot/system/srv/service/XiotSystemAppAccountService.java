package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemAppAccount;

import java.util.List;

/**
 * <p>
 * 应用平台账号信息。订阅用 服务类
 * </p>
 *
 * @author goodyear
 * @since 2020-08-28
 */
public interface XiotSystemAppAccountService extends IService<XiotSystemAppAccount> {

    List<XiotSystemAppAccount> getAccountListByAppInfo(Long appId);

    void removeAccountByAppId(Long id);
}
