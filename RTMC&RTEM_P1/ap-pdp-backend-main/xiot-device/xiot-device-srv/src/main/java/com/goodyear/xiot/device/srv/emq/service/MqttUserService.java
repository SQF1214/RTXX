package com.goodyear.xiot.device.srv.emq.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.srv.emq.entity.MqttUser;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author 余卫青
 * @since 2022-04-08
 */
public interface MqttUserService extends IService<MqttUser> {


    void addOrUpdateNormalUser(String username, String password, String salt);

    void deleteMqttUser(String username);

    MqttUser getUserByUsername(String username);

}
