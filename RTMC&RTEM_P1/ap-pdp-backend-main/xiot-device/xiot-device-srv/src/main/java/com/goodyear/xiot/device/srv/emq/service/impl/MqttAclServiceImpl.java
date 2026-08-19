

package com.goodyear.xiot.device.srv.emq.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.emq.entity.MqttAcl;
import com.goodyear.xiot.device.srv.emq.mapper.MqttAclMapper;
import com.goodyear.xiot.device.srv.emq.service.MqttAclService;
import org.springframework.stereotype.Service;


/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 余卫青
 * @since 2022-04-08
 */
@Service
public class MqttAclServiceImpl extends ServiceImpl<MqttAclMapper, MqttAcl> implements MqttAclService {

}
