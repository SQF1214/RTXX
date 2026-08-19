package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.api.model.vo.AlarmConditionVo;
import com.goodyear.xiot.device.api.model.vo.AlarmConditionVo;
import com.goodyear.xiot.device.srv.entity.EquipmentConfiguration;
import java.util.List;

/**
 * <p>
 * 设备配置信息表 服务类
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
public interface EquipmentConfigurationService extends IService<EquipmentConfiguration> {

    List<String> getDistinctValuesByCondition(AlarmConditionVo conditionVo);
}
