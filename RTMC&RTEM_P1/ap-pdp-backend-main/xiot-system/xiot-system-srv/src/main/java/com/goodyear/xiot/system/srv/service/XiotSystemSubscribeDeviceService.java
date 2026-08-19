package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemSubscribeDeviceVo;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemSubscribeDevice;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author goodyear
 * @since 2020-08-24
 */
public interface XiotSystemSubscribeDeviceService extends IService<XiotSystemSubscribeDevice> {

    void removeBySubscribeId(Long id);

    Page<XiotSystemSubscribeDeviceVo> getVoPage(Long current, Long size, Long subscribeId);

    void updateDevice(Long subscribeId, List<Long> devIds);

    void addDevice(Long subscribeId, List<Long> devIds);

    void deleteDevice(Long subscribeId, List<Long> devIds);

    List<XiotSystemSubscribeDevice> getListBySubscribeId(Long id);

    List<Long> getAllDeviceIdList();
}
