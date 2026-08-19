package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.api.model.dto.XiotDevMapModelDto;
import com.goodyear.xiot.device.api.model.vo.MapDevModelDataRespVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevMapModelAddVo;
import com.goodyear.xiot.device.srv.entity.XiotDevMapModel;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author goodyear
 * @since 2021-01-18
 */
public interface XiotDevMapModelService extends IService<XiotDevMapModel> {

    /**
     * 根据设备id获取设备对应的物模型（属性）集合
     *
     * @param devId
     * @return
     */
    List<XiotDevMapModel> getDeviceModelByDevId(Long devId);


    /**
     * 覆盖地图物模型
     *
     * @param devId      设备Id
     * @param moduleList 物模型列表
     */
    void coverModelList(Long devId, List<XiotDevMapModelDto> moduleList);

    /**
     * 根据设备Id删除物模型绑定
     *
     * @param devId
     */
    void removeModelListByDevId(Long devId);

    /**
     * 更新设备位置
     *
     * @param devDeviceVo
     */
    void updateDeviceLocation(XiotDevMapModelAddVo devDeviceVo);

    /**
     * 添加设备位置信息
     *
     * @param devDeviceVo
     */
    void addDeviceLocation(XiotDevMapModelAddVo devDeviceVo);

    /**
     * 删除设备位置信息
     *
     * @param devId
     */
    void removeDeviceLocation(Long devId);

    /**
     * 地图上获取上报的属性值
     *
     * @param devId
     * @return
     */
    List<MapDevModelDataRespVo> getDevModelsData(Long devId);
}
