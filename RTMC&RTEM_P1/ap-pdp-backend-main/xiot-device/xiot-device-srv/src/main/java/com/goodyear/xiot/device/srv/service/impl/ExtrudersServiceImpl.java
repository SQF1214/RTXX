

package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.ExtruderStatus;
import com.goodyear.xiot.device.srv.entity.PmSetting;
import com.goodyear.xiot.device.srv.mapper.ExtruderStatusMapper;
import com.goodyear.xiot.device.srv.mapper.PmSettingMapper;
import com.goodyear.xiot.device.srv.service.ExtrudersService;
import com.goodyear.xiot.device.srv.service.PmSettingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * <p>
 * 挤出机停机数据表 服务实现类
 * </p>
 *
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class ExtrudersServiceImpl extends ServiceImpl<ExtruderStatusMapper, ExtruderStatus> implements ExtrudersService {

}
