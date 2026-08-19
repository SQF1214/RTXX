package com.goodyear.xiot.device.srv.store.service;

import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevCtrlDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevEventDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropertyDto;

import java.util.List;

/**
 * 〈功能概述〉<br>
 *
 * @className: IRtDataService
 * @package: com.goodyear.xiot.device.srv.store.service
 * @author: fred
 * @date: 2021/12/27 8:01
 */
public interface IRtDataService {
    /**
     * 1. 维护设备实时数据
     * 2. 维持设备影子
     * 3. 维护设备心跳
     * 4. 维护设备最后一次上线时间
     *
     * @param dataList
     */
    void updateRtData(List<XiotDevPropertyDto> dataList);

    /**
     * 1.维护设备心跳
     * 2. 维护设备最后一次上线时间
     * @param dataList
     */
    void updateHeartData(List<? extends XiotDevCtrlDto> dataList);

}
