

package com.goodyear.xiot.device.srv.service.impl;

import com.goodyear.xiot.device.srv.entity.XiotDevShadow;
import com.goodyear.xiot.device.srv.mapper.XiotDevShadowMapper;
import com.goodyear.xiot.device.srv.service.XiotDevShadowService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * <p>
 * 设备影子指令表 服务实现类
 * </p>
 *
 * @author 余卫青
 * @since 2023-09-22
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class XiotDevShadowServiceImpl extends ServiceImpl<XiotDevShadowMapper, XiotDevShadow> implements XiotDevShadowService {

}
