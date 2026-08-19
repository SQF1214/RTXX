package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.srv.entity.emq.MqttUser;
import com.goodyear.xiot.system.srv.mapper.emq.MqttUserMapper;
import com.goodyear.xiot.system.srv.service.MqttAclService;
import com.goodyear.xiot.system.srv.service.MqttUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class MqttUserServiceImpl extends ServiceImpl<MqttUserMapper, MqttUser> implements MqttUserService {
    @Override
    public void removeAccount(String account) {
        Map<String,Object> map = new HashMap<>();
        map.put("username",account);
        this.removeByMap(map);
    }

    @Override
    public boolean createAccount(String account, String password) {
        MqttUser user = new MqttUser();
        user.setPassword(password);
        user.setUsername(account);
        return this.save(user);
    }
}
