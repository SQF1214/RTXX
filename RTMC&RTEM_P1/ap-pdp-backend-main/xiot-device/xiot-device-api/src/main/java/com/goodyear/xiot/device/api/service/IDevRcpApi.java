package com.goodyear.xiot.device.api.service;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.dto.*;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.FeignInterceptor;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdDto;
import com.goodyear.xiot.device.api.model.dto.es.SkuAvgEnergyTableVo;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.api.service.hytrix.DeviceRpcApiHystrix;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 〈功能概述〉<br>
 *
 * @interfacename: IDeviceRcpApi
 * @package: com.goodyear.xiot.device.api.service.hystrix
 * @author: fred
 * @date: 2021/12/22 13:47
 */
@FeignClient(
        value = "xiot-device-srv",
        fallback = DeviceRpcApiHystrix.class,
        configuration = FeignInterceptor.class,
        contextId = "base"
)
public interface IDevRcpApi {

    /**
     * type 1是最新  2 是过去一天 3 是过去三天 4是过去一周
     *
     * @param dto
     * @return
     */
    @PostMapping(value = "/rpc/device/prod/getModelDetail")
    R<XiotDevProdModuleDataVo> getModelDetail(@RequestBody @Validated XiotAdminDeviceModelDataDto dto) throws IOException;

    @GetMapping(value = "/rpc/device/prod/getByProdTypeId")
    R<List<XiotDevProdVo>> getByProdTypeId(@RequestParam("prodTypeId") Long prodTypeId);

    @GetMapping(value = "/rpc/device/prod/getById")
    R<XiotDevDeviceDto> getDevById(@RequestParam("devId") Long devId);

    @GetMapping(value = "/rpc/device/prod/getByIdS")
    R<XiotDevDeviceDto> getDevByIds(@RequestParam("devIds") ArrayList<Long> devIds);

    @GetMapping(value = "/rpc/device/prod/get")
    R<XiotDevProdDto> getProd(@RequestParam("prodId") Long prodId);

    @GetMapping(value = "/rpc/device/prod/getByNo")
    R<XiotDevProdDto> getProdByNo(@RequestParam("prodNo") String prodNo);

    /**
     * 查询挤出机停机时间
     * @param startTime
     * @param endTime
     * @return
     */
    @GetMapping(value = "/rpc/device/prod/getExtruderDownTimes")
    R<Long> getExtruderDownTimes(@RequestParam("startTime") LocalDateTime startTime,@RequestParam("endTime") LocalDateTime endTime);
    /*- 产品类型RPC接口      -*/

    /**
     * 1.根据用户id获取产品类型列表（老系统的接口：/asset/product/type/listNew）
     *
     * @return
     */
    @GetMapping(value = "/rpc/device/prodtype/list")
    R<List<XiotDevProdTypeVo>> listProdType();

    /*- 产品及物模型 RPC接口  -*/

    /**
     * 3.获取设备分页列表 （老系统接口：/asset/device/list）
     *
     * @param current
     * @param size
     * @param
     * @return
     */
    @GetMapping(value = "/rpc/device/dev/list")
    R<Page<XiotDevDeviceDto>> listDev(@RequestParam("current") Long current,
                                      @RequestParam("size") Long size,
                                      @RequestParam("prodId") Long prodId);

    /**
     * 分页查询设备
     *
     * @param current
     * @param size
     * @param xiotDevDeviceVo
     * @return
     */
    @PostMapping(value = "/rpc/device/dev/page")
    R<Page<XiotDevDeviceVo>> pageDevice(@RequestParam("current") Long current, @RequestParam("size") Long size,
                                        @RequestBody XiotDevDeviceVo xiotDevDeviceVo);

    /**
     * 6.根据设备编码获取设备信息
     *
     * @param devNo
     * @return
     */
    @GetMapping(value = "/rpc/device/dev/get")
    R<XiotDevDeviceDto> getDev(@RequestParam("devNo") String devNo);

    /**
     * 根据设备编码获取设备id kafka调用 需要忽略租户
     *
     * @param devNo
     * @return
     */
    @GetMapping(value = "/rpc/device/dev/getDevIdByDevNo")
    Long getDevIdByDevNo(@RequestParam("devNo") String devNo);


    @GetMapping(value = "/rpc/device/dev/getProdIDByNo")
    Long getProdIdByNo(@RequestParam("devNo") String devNo);

    /**
     * 4.根据产品id 获取物模型列表（老系统接口：/asset/product/model/list）
     *
     * @param
     * @return
     */
    @GetMapping(value = "/rpc/device/dev/prod/getLatestModel")
    R listProdModel(@RequestParam("prodId") Long prodId);

    /**
     * 5.根据设备id集合 批量获取物模型数据（老系统接口：/asset/device/model/getDetailsByDevIds）
     */
    @GetMapping(value = "/rpc/device/dev/getProdModelByDevIds")
    R getProdModelListByDevId(@RequestParam("current") int current,
                              @RequestParam("size") int size, @RequestParam(value = "devIds") ArrayList<Long> devIds);


    //    @RequestMapping(value = "/dev/setProperty")
//    R doSetProperty (XiotDevPropertyDto dto , IDevCtrlCallback ctrlCallback , long timeout);
//
//    @RequestMapping(value = "/dev/callService")
//    R doServiceCall (XiotDevSrvCallDto dto , IDevCtrlCallback ctrlCallback , long timeout);


    @GetMapping(value = "/rpc/device/dev/getDevWithoutTenantId")
    R<XiotDevDeviceDto> getDevWithoutTenantId(@RequestParam("devNo") String devNo);

    /**
     * 验证传入的mqtt用户名和密码是否正确
     *
     * @param username
     * @param password
     * @return
     */
    @GetMapping(value = "/rpc/device/mqtt/verifyMqttUser")
    R<String> verifyMqttUser(@RequestParam String username, @RequestParam String password);


    @GetMapping(value = "/rpc/device/getProdModel")
    R<List<JSONObject>> getProdModelByProdNo(@RequestParam String tenantId, @RequestParam String prodNo);

    @GetMapping(value = "/rpc/device/findByIds")
    R<Map<Long, XiotDevDeviceDto>> findByIds(@RequestParam(value = "devIds") Collection<Long> devIds);

    @PostMapping(value = "/rpc/device/findByDevNameAndProdId")
    R<Set<Long>> findByDevNameAndProdId(@RequestBody XiotDevDeviceVo deviceVo);
//    /**
//     * 根据SKU获取平均能耗数据
//     * @param sku SKU编号
//     * @return 平均能耗数据
//     */
//    @GetMapping(value = "/rpc/device/sku/avg-energy")
//    R<SkuAvgEnergyTableVo> getSkuAvgEnergyBySku(@RequestParam("sku") String sku);
    /**
     * 合并新增和同步操作的RPC接口
     * @param syncSnapshotVo 包含所有快照信息的VO
     * @return 统一返回结果
     */
    @PostMapping("/rpc/device/syncSnapshot")
    R<String> syncSnapshot(@RequestBody SyncSnapshotVo syncSnapshotVo);

    /**
     * 根据subPartId获取设备信息
     * @param subPartId
     * @return
     */
    @PostMapping("/rpc/device/getEquipmentBySubPartId")
    R<EquipmentConfigurationDto> getEquipmentBySubPartId(@RequestParam("subPartId") String subPartId);
}
