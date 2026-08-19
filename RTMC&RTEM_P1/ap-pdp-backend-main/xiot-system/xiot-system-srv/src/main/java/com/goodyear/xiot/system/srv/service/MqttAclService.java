package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.srv.entity.emq.MqttAcl;

public interface MqttAclService extends IService<MqttAcl> {

        boolean addAcl(MqttAcl acl);
}
