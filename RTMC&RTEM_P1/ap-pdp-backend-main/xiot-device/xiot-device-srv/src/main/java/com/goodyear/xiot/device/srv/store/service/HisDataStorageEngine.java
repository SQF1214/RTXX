package com.goodyear.xiot.device.srv.store.service;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.dto.DeviceEventDto;
import com.goodyear.xiot.device.api.model.dto.EventHistoryReqVo;
import com.goodyear.xiot.device.api.model.dto.XiotAdminDeviceModelDataDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.srv.base.dto.TimeSeriesData;
import com.goodyear.xiot.device.srv.web.share.vo.DeviceHistoryShareResVo;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/11/30 16:40
 **/
public interface HisDataStorageEngine {
    String TIME_FIELD = "timestamp";

    /**
     * 批量存储
     *
     * @param metric   多指表名
     * @param dataList 数据
     */
    void saveBatch(String metric, List<TimeSeriesData> dataList);

    /**
     * 属性上报存储表名
     *
     * @param tenantId 租户id
     * @param prodNo   产品编码
     */
    String getPropMetric(String tenantId, String prodNo);

    /**
     * 事件上报存储表名
     *
     * @param tenantId  租户id
     * @param productNo 产品编码
     * @param eventSign 事件sign
     */
    String getEventMetric(String tenantId, String productNo, String eventSign);

    /**
     * 创建表结构
     *
     * @param tenantId 租户id
     * @param prodNo   产品编码
     */
    void registerMetaData(String tenantId, String prodNo);

    /**
     * 获取事件数据
     *
     * @param page     分页参数
     * @param eventDto 查询dto
     */
    Page<DeviceEventVo> getDeviceEventVoPage(Page<DeviceEventVo> page, DeviceEventDto eventDto);


    /**
     * 获取 单设备 单属性 历史数据
     *
     * @param resVo
     * @return
     */
    List<XiotDevProdModuleDataVo> getPropDataPage(DeviceHistoryResVo resVo);

    /**
     * 获取 单设备  多属性 历史数据（首页地图常用）
     *
     * @param resVo
     * @return
     */
    List<JSONObject> getPropDataGraph(DeviceHistoryResVo2 resVo, XiotDevDeviceDto dto);

    /**
     * 属性历史数据导出
     *
     * @param resVo
     * @param httpResponse
     */
    void exportHistory(DeviceHistoryShareResVo resVo, HttpServletResponse httpResponse);

    /**
     * 获取属性平均值统计
     *
     * @param resVo
     * @return
     */
    Map<String, List<JSONObject>> getHistoryAvgDataForOneProd(DeviceHistoryShareResVo resVo);

    /**
     * 数据查看专用 同一产品下多个设备获取历史数据
     *
     * @param resVo
     * @return
     */
    List<JSONObject> getHistoryDataForDataShow(DeviceHistoryShareResVo resVo);

    /**
     * 获取同设备类型  多设备 多属性 历史数据
     *
     * @param resVo
     * @param chartReturn 控制是根据物模型的returnInChart进行筛选，还是resVo的signs进行筛选
     * @return
     */
    Map<String, List<JSONObject>> getHistoryDataForOneProd(DeviceHistoryShareResVo resVo, boolean chartReturn);

    /**
     * 查询事件历史数据  时间范围查询
     *
     * @param reqVo
     * @return
     */
    Map<String, List<JSONObject>> getEventHistoryData(EventHistoryReqVo reqVo);

    /**
     * 查询事件历史数据  其他条件查询
     *
     * @param reqVo
     * @return
     */
    Map<String, List<JSONObject>> getEventHistoryDataByQueryDto(EventHistoryReqVo reqVo);

    /**
     * 获取事件最新数据
     *
     * @param reqVo
     * @return
     */
    Map<String, JSONObject> getEventLatestData(EventHistoryReqVo reqVo);

    /**
     * 获取属性数据（首页地图）
     *
     * @param tenantId 租户id
     * @param prodNo   产品编码
     * @param devNo    设备编码
     * @param signList 要查询的属性列表
     */
    List<MapDevModelDataRespVo> getDevDataForMap(String tenantId, String prodNo, String devNo, List<String> signList);

    /**
     * rpc接口使用  查询属性上报数据
     *
     * @param dto 查询dto
     */
    XiotDevProdModuleDataVo getModelDetail(XiotAdminDeviceModelDataDto dto) throws IOException;
}
