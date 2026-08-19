package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.dto.DeviceExportDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.vo.DevicePageMapModelVo;
import com.goodyear.xiot.device.api.model.vo.DeviceServiceVo;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.store.job.TimeData;
import com.goodyear.xiot.device.srv.web.share.vo.ZHDeviceShareVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 设备表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
public interface XiotDevDeviceMapper extends BaseMapper<XiotDevDevice> {

    @Select("select dev_access_mode,dev_no, prod_no,device.tenant_id,prod.heart from xiot_dev_device device join xiot_dev_prod prod on device.prod_id = prod.prod_id " +
            "where device.is_delete = '0' and prod.is_delete = '0' and is_startfx = '1'")
    List<DeviceServiceVo> getFxDevice();


    /**
     * 获取所有hj212设备和心跳周期
     * 定时任务使用 需过滤掉租户验证
     *
     * @return
     */
    @Select(" select device.dev_access_mode,device.id, dev_no as device_no, prod_no, heart, device.tenant_id from xiot_dev_device device join xiot_dev_prod prod on device.prod_id = prod.prod_id join xiot_dev_protocol protocol on protocol.id = prod.protocol_id where prod.is_delete = 0 and device.is_delete = 0 and device.is_timing = 1 and protocol.code = 'HJ212' ")
    @InterceptorIgnore(tenantLine = "true")
    List<TimeData> getAllHJ212Device();

    /**
     * 设备条件分页查询
     *
     * @param page
     * @param qw
     * @return
     */
    Page<XiotDevDeviceDto> getPage(Page<XiotDevDeviceDto> page, @Param(Constants.WRAPPER) Wrapper<XiotDevDevice> qw);

    /**
     * 首页获取设备列表，需关联告警库，因为需要根据状态进行排序
     * @param page
     * @param qw
     * @param tenantId
     * @param userId
     * @return
     */
    Page<DevicePageMapModelVo> pageMapModelDevice(Page<DevicePageMapModelVo> page, @Param(Constants.WRAPPER) Wrapper<XiotDevDevice> qw, Long tenantId, Long userId);

    /**
     * 根据主键查找
     *
     * @param id
     * @return
     */
    XiotDevDeviceDto findById(Long id);

    /**
     * 通过产品编码，查询该产品下的所有设备
     * @param prodNo
     * @return
     */
    @Select("select id, status, dev_name, device.prod_id from xiot_dev_device device join xiot_dev_prod prod on device.prod_id = prod.prod_id and prod.is_delete = 0 where device.is_delete = 0 and prod_no = #{prodNo}")
    List<XiotDevDevice> findByProdNo(String prodNo);


    /**
     * 根据设备品类编码查找
     *
     * @param prodType
     * @return
     */
    List<XiotDevDeviceDto> findByProdTypeNo(String prodType);

    /**
     * 根据点位id,获取每个点位的设备安装数量
     *
     * @param posId
     * @return
     */
    @Select("select prod.prod_name, count(device.id) total from xiot_dev_device device left join xiot_dev_prod prod on device.prod_id = prod.prod_id " +
            "where device.pos_id = #{posId} group by prod_name")
    List<Map<String, Object>> getPosAzxx(String posId);

    /**
     * 根据devNo查找
     *
     * @param devNo
     * @return
     */
    XiotDevDeviceDto findByNo(String devNo);

    /**
     * 微服务后台调用的接口，没有身份信息，故过滤租户验证
     *
     * @param devNo
     * @return
     */
    @Select("select id from xiot_dev_device where dev_no=#{devNo}")
    @InterceptorIgnore(tenantLine = "true")
    Long findIdByDevNo(String devNo);

    /**
     * 微服务后台调用的接口，没有身份信息，故过滤租户验证
     *
     * @param prodNo
     * @return
     */
    @Select("select prod_id from xiot_dev_prod where prod_no=#{prodNo}")
    @InterceptorIgnore(tenantLine = "true")
    Long getProdIdByNo(String prodNo);

    List<DeviceExportDto> getExportDevice(@Param(Constants.WRAPPER) QueryWrapper<XiotDevDevice> qw);

    /**
     * 根据devNo编码列表查找
     *
     * @param devNos
     * @return
     */
    List<XiotDevDeviceDto> findByNos(@Param("devNos") List<String> devNos);

    /**
     * 设备台账分页查询
     *
     * @param page
     * @param qw
     * @return
     */
    Page<XiotDevDeviceDto> getDevPage(Page<XiotDevDeviceDto> page, @Param(Constants.WRAPPER) QueryWrapper<XiotDevDevice> qw);

    Page<XiotDevDeviceDto> getDevPage2(Page<XiotDevDeviceDto> page, @Param(Constants.WRAPPER) QueryWrapper<XiotDevDevice> qw);

    /**
     * 获取所有设备的心跳间隔，获取配置了心跳的设备
     * 定时任务使用 需过滤掉租户验证
     *
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("select dev_no deviceNo, device.status, heart, device.id, device.tenant_id, prod_no from xiot_dev_device device " +
            "join xiot_dev_prod prod on device.prod_id = prod.prod_id where device.is_delete = 0 and is_standard = 0 and heart is not null")
    List<TimeData> getAllDeviceHeart();

    /**
     * 批量更新设备状态
     * 定时任务使用 需过滤掉租户验证
     *
     * @param status
     * @param ids
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateDevStatusByIds(String status, List<Long> ids);

    /**
     * 根据devNo更新设备状态
     * kafka监听到的修改 需要过滤掉租户验证
     *
     * @param status
     * @param tenantId
     * @param devNo
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("update xiot_dev_device  set status=${status} where tenant_id=${tenantId} and dev_no=${devNo}")
    void updateDevStatus(String status, String tenantId, String devNo);

    /**
     * 共享接口：设备台账返回
     *
     * @param page
     * @param qw
     * @return
     */
    Page<ZHDeviceShareVo> deviceShare(Page<XiotDevDevice> page, @Param(Constants.WRAPPER) QueryWrapper<XiotDevDevice> qw);

    @Select("SELECT * FROM xiot_device.xiot_dev_device where dev_no =  #{devNo}")
    XiotDevDevice selectOneByDevNo(String devNo);

    @Update("update xiot_dev_device set is_delete='0' where tenant_id=${dev.tenantId} and id=${dev.id}")
    void recoverDev(@Param("dev") XiotDevDevice dev);
}
