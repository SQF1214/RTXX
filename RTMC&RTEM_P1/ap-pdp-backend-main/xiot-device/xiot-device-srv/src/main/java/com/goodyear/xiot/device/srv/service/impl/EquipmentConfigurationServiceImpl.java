

package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.api.model.vo.AlarmConditionVo;
import com.goodyear.xiot.device.api.model.vo.AlarmConditionVo;
import com.goodyear.xiot.device.srv.entity.EquipmentConfiguration;
import com.goodyear.xiot.device.srv.mapper.EquipmentConfigurationMapper;
import com.goodyear.xiot.device.srv.service.EquipmentConfigurationService;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;


/**
 * <p>
 * 设备配置信息表 服务实现类
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class EquipmentConfigurationServiceImpl extends ServiceImpl<EquipmentConfigurationMapper, EquipmentConfiguration> implements EquipmentConfigurationService {

    @Override
    public List<String> getDistinctValuesByCondition(AlarmConditionVo conditionVo) {
        LambdaQueryWrapper<EquipmentConfiguration> queryWrapper = new LambdaQueryWrapper<>();

        // 使用 switch 语句来动态构建查询
        // 关键改动：在每个 case 中使用 .select() 方法指定要查询的列
        switch (conditionVo.getSign().toUpperCase()) {
            case "AREA":
                queryWrapper.select(EquipmentConfiguration::getArea) // 指定只查询 area 列
                    .eq(StringUtils.hasText(conditionVo.getEquipmentName()), EquipmentConfiguration::getEquipmentName, conditionVo.getEquipmentName())
                    .eq(StringUtils.hasText(conditionVo.getEquipmentPartName()), EquipmentConfiguration::getEquipmentPartName, conditionVo.getEquipmentPartName())
                    .eq(StringUtils.hasText(conditionVo.getSubPartName()), EquipmentConfiguration::getSubPartName, conditionVo.getSubPartName());
                break;

            case "EQUIPMENT":
                queryWrapper.select(EquipmentConfiguration::getEquipmentName) // 指定只查询 equipmentName 列
                    .eq(StringUtils.hasText(conditionVo.getArea()), EquipmentConfiguration::getArea, conditionVo.getArea())
                    .eq(StringUtils.hasText(conditionVo.getEquipmentPartName()), EquipmentConfiguration::getEquipmentPartName, conditionVo.getEquipmentPartName())
                    .eq(StringUtils.hasText(conditionVo.getSubPartName()), EquipmentConfiguration::getSubPartName, conditionVo.getSubPartName());
                break;

            case "EQUIPMENTPART":
                queryWrapper.select(EquipmentConfiguration::getEquipmentPartName) // 指定只查询 equipmentPartName 列
                    .eq(StringUtils.hasText(conditionVo.getArea()), EquipmentConfiguration::getArea, conditionVo.getArea())
                    .eq(StringUtils.hasText(conditionVo.getEquipmentName()), EquipmentConfiguration::getEquipmentName, conditionVo.getEquipmentName())
                    .eq(StringUtils.hasText(conditionVo.getSubPartName()), EquipmentConfiguration::getSubPartName, conditionVo.getSubPartName());
                break;

            case "SUBPART":
                queryWrapper.select(EquipmentConfiguration::getSubPartName) // 指定只查询 subPartName 列
                    .eq(StringUtils.hasText(conditionVo.getArea()), EquipmentConfiguration::getArea, conditionVo.getArea())
                    .eq(StringUtils.hasText(conditionVo.getEquipmentName()), EquipmentConfiguration::getEquipmentName, conditionVo.getEquipmentName())
                    .eq(StringUtils.hasText(conditionVo.getEquipmentPartName()), EquipmentConfiguration::getEquipmentPartName, conditionVo.getEquipmentPartName());
                break;

            default:
                return Collections.emptyList();
        }

        List<Object> objectResults = baseMapper.selectObjs(queryWrapper);

        if (objectResults == null || objectResults.isEmpty()) {
            return Collections.emptyList();
        }

        // 将 List<Object> 转换为 List<String>，并过滤 null 和去重
        return objectResults.stream()
            .filter(Objects::nonNull)
            .map(Object::toString) // 将 Object 安全地转为 String
            .distinct()
            .collect(Collectors.toList());
    }
}
