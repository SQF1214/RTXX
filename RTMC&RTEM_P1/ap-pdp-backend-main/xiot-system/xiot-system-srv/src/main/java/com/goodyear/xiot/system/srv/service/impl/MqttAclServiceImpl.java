package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.srv.entity.emq.MqttAcl;
import com.goodyear.xiot.system.srv.mapper.emq.MqttAclMapper;
import com.goodyear.xiot.system.srv.service.MqttAclService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class MqttAclServiceImpl extends ServiceImpl<MqttAclMapper, MqttAcl> implements MqttAclService {
    @Override
    public boolean addAcl(MqttAcl acl) {
        return this.save(acl);
    }
}
