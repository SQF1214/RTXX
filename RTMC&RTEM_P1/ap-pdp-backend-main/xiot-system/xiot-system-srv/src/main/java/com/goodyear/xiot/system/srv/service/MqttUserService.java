package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.srv.entity.emq.MqttUser;

public interface MqttUserService  extends IService<MqttUser> {
      void removeAccount(String account);
    boolean createAccount(String account, String password);
}
