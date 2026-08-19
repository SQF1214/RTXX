

package com.goodyear.xiot.device.srv.service.impl;

import com.goodyear.xiot.device.srv.service.ProtocolService;
import com.goodyear.xiot.device.srv.entity.XiotDevProtocol;
import com.goodyear.xiot.device.srv.mapper.ProtocolMapper;
import com.goodyear.xiot.device.srv.service.ProtocolService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * <p>
 * 设备接入协议表 服务实现类
 * </p>
 *
 * @author 余卫青
 * @since 2023-10-27
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class ProtocolServiceImpl extends ServiceImpl<ProtocolMapper, XiotDevProtocol> implements ProtocolService {

}
