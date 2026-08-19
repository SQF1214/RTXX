package com.goodyear.xiot.system.srv.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import com.goodyear.xiot.system.srv.mapper.system.XiotSystemAppAccountMapper;
import com.goodyear.xiot.system.srv.service.MqttUserService;
import com.goodyear.xiot.system.srv.service.XiotSystemAppAccountService;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemAppAccount;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 应用平台账号信息。订阅用 服务实现类
 * </p>
 *
 * @author goodyear
 * @since 2020-08-28
 */
@Service
public class XiotSystemAppAccountServiceImpl extends ServiceImpl<XiotSystemAppAccountMapper, XiotSystemAppAccount> implements XiotSystemAppAccountService {

    @Autowired // NOSONAR
    private MqttUserService mqttUserService;
    @Override
    public List<XiotSystemAppAccount> getAccountListByAppInfo(Long appId) {
        QueryWrapper<XiotSystemAppAccount> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemAppAccount::getAppId,appId);
        return this.list(queryWrapper);
    }

    @Override
    public void removeAccountByAppId(Long id) {

        List<XiotSystemAppAccount> accountList=this.getAccountListByAppInfo(id);
        for (XiotSystemAppAccount appAccount:accountList){
            if (appAccount.getPlatform().equals("mqtt")){
                String account=appAccount.getAccount();
                mqttUserService.removeAccount(account);
            }else{
                log.error("不支持的平台账号:"+appAccount);
            }
        }


    }
}
