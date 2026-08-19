package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.annotation.SqlParser;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.dto.FxServLogDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevServiceLogHeartDto;
import com.goodyear.xiot.device.api.model.vo.DeviceServiceLogDetailVo;
import com.goodyear.xiot.device.api.model.vo.DeviceServiceVo;
import com.goodyear.xiot.device.srv.entity.XiotDevServiceLog;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 服务调用记录表 Mapper 接口
 * </p>
 *
 * @author 余卫青
 * @since 2022-03-04
 */
public interface XiotDevServiceLogMapper extends BaseMapper<XiotDevServiceLog> {

    Page<DeviceServiceVo> page(Page<DeviceServiceVo> page, @Param(Constants.WRAPPER) QueryWrapper<DeviceServiceVo> qw, Integer srvType);

    Page<DeviceServiceLogDetailVo> detail(Page<DeviceServiceLogDetailVo> page, @Param(Constants.WRAPPER) QueryWrapper<DeviceServiceLogDetailVo> qw);

    Page<DeviceServiceLogDetailVo> pageServiceLog(Page<DeviceServiceLogDetailVo> page, @Param(Constants.WRAPPER) QueryWrapper<DeviceServiceLogDetailVo> qw);
    /**
     * 获取所有未完成的服务调用，防止宕机服务一直未完成
     * 全局用过滤租户验证
     * @param qw
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("select servicelog .*,prod.heart from xiot_dev_service_log servicelog join xiot_dev_prod prod on servicelog.prod_no = prod.prod_no ${ew.customSqlSegment}")
    List<XiotDevServiceLogHeartDto> getAll(@Param(Constants.WRAPPER) LambdaQueryWrapper<XiotDevServiceLog> qw);

    /**
     * 获取开启防汛前设备保存的采集周期和发送周期
     * @return
     */
    List<FxServLogDto> getBeforeFxConf();



}
