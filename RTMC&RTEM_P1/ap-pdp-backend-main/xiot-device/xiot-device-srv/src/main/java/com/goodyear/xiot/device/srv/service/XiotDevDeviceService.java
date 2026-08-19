package com.goodyear.xiot.device.srv.service;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.device.api.model.dto.*;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.api.model.dto.*;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropSetReplyDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevSrvCallReplyDto;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.web.share.vo.DeviceHistoryShareResVo;
import com.goodyear.xiot.device.srv.web.share.vo.ZHDeviceShareVo;
import org.springframework.web.context.request.async.DeferredResult;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * <p>
 * 设备表 服务类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
public interface XiotDevDeviceService extends IService<XiotDevDevice> {
    String SHADOW_INIT = "{\"state\":{\"reported\":{},\"desired\":{}},\"metadata\":{\"reported\":{},\"desired\":{}},\"timestamp\":0}";

    /**
     * 添加设备
     *
     * @param deviceAddVo
     */
    XiotDevDevice addDevice(DeviceAddVo deviceAddVo);

    /**
     * 更新设备
     *
     * @param updateVo
     * @return
     */
    R<DeviceUpdateVo> updateDevice(DeviceUpdateVo updateVo);

    /**
     * 删除设备
     *
     * @param id
     */
    void deleteDevice(Long id);

    /**
     * 设备控制，修改设备的上报的属性值
     *
     * @param dto
     * @return
     */
    DeferredResult<R<XiotDevPropSetReplyDto>> controlDevice(XiotDevicePropDto dto);

    /**
     * rpc调用：修改设备属性
     *
     * @param dto
     * @return
     */
    CompletableFuture<XiotDevPropSetReplyDto> controlDeviceRpc(XiotDevicePropDto dto);

    /**
     * 获取设备事件数据
     *
     * @param page
     * @param eventDto
     * @return
     */
    Page<DeviceEventVo> getEventData(Page<DeviceEventVo> page, DeviceEventDto eventDto);

    List<MapModelVo> getMapModelShow(List<String> devNos);

    /**
     * 根据id查找设备
     *
     * @param id
     * @return
     */
    XiotDevDeviceVo findById(Long id);

    /**
     * 批量添加设备
     *
     * @param deviceAddVoList
     */
    void addDevice(List<DeviceAddVo> deviceAddVoList);

    /**
     * 获取设备各种状态的数量
     *
     * @param domain
     * @param userOrGroupId 用户id/用户组id
     * @return
     */
    Map<String, Integer> getStatus(UserDomain domain, Long userOrGroupId, String userType);

    /**
     * 获取可以添加的网关子设备
     *
     * @param page
     * @param xiotDevDeviceVo
     * @param domain
     * @return
     */
    Page<XiotDevDeviceVo> getGatewayDevice(Page<XiotDevDeviceDto> page, XiotDevDeviceVo xiotDevDeviceVo, UserDomain domain);

    Page<DevicePageMapModelVo> pageMapModelDevice(Page<DevicePageMapModelVo> page, XiotDevDeviceVo queryVo, UserDomain domain);

    /**
     * 分页条件获取设备
     *
     * @param page
     * @param xiotDevDeviceVo
     * @param domain
     * @return
     */
    Page<XiotDevDeviceVo> pageDevice(Page<XiotDevDeviceDto> page, XiotDevDeviceVo xiotDevDeviceVo, UserDomain domain);


    List<DeviceExportDto> getExportDevice(XiotDevDeviceVo queryVo, UserDomain domain);

    Integer getFrequency(String prodNo, String devNo, String tenantId);

    String getIccid(String prodNo, String devNo, String tenantId);


    // 中山水务电子水池设备状态判断
    //电子水尺  y00000-Rtd 上报数据大于0时，心跳 35分钟 (210Os)来检测设备状态，数据等于小于0时，按照数据库规则判断
    String getY00000Rtd(String prodNo, String devNo, String tenantId);

    List<XiotDevDeviceDto> findByNos(List<String> devNos);

    R<String> startFx();


    void sendTimingCommand(String taskType, Consumer<Message> consumer);

    /**
     * @param resVo
     * @return
     */
    List<JSONObject> getHistoryDataForOneProd(DeviceHistoryShareResVo resVo);

    /**
     * 分页条件查询
     *
     * @param page
     * @param qw
     * @return
     */
    Page<XiotDevDeviceVo> getPage(Page<XiotDevDeviceDto> page, Wrapper<XiotDevDevice> qw);


    Page<XiotDevDeviceDto> pageDev(Page<XiotDevDeviceDto> page, Long prodId);

    /**
     * 为中山写的一个加快获取设备实时数据
     *
     * @param propDto
     * @return
     */
    List<DevicePropVo> getPropDataList2(ZHDeviceShareVo propDto);

    /**
     * 获取属性上报的数据:最后一次上报的数据
     *
     * @return
     */
    List<DevicePropVo> getPropDataList(XiotDevicePropDto propDto);

    /**
     * 获取指定产品下所有设备的最新数据
     *
     * @param prodNo 产品编码
     * @return
     */
    Map<String, List<DevicePropVo>> getPropDataByProdNo(String prodNo);

    Map<String, List<DevicePropVo>> getAllPropDataList(List<String> devNos);

    /**
     * 获取某个指定属性的数据
     *
     * @param propDto
     * @return
     */
    DevicePropVo getProdDataBySign(XiotDevicePropDto propDto);

    /**
     * 修改设备影子设置
     *
     * @param tenantId
     * @param prodNo
     * @param devNo
     */
    void sendShadowCommand(String tenantId, String prodNo, String devNo);

    /**
     * 根据服务sign调用服务
     *
     * @param vo
     * @return
     */
    DeferredResult<R> callServiceBySign(XiotDeviceCallServiceDto vo);

    /**
     * 根据服务sign调用服务 rpc调用
     *
     * @param vo
     * @return
     */
    CompletableFuture<XiotDevSrvCallReplyDto> callServiceBySignRpc(XiotDeviceCallServiceDto vo);


    JSONObject getShadow(String tenantId, String prodNo, String devNo);

    void setShadow(XiotDevicePropDto propDto);


    R<String> closeFx();
}
