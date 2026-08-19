package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.vo.XiotDevOfflineVo;
import com.goodyear.xiot.device.srv.entity.XiotDevOffline;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * 设备离线记录表 Mapper 接口
 * </p>
 *
 * @author 余卫青
 * @since 2023-12-07
 */
public interface XiotDevOfflineMapper extends BaseMapper<XiotDevOffline> {
    @Select("select offline.*, dev_name, dev_no, prod_name, device.status from xiot_dev_offline offline join xiot_dev_device device on offline.dev_id = device.id and is_delete = 0 join xiot_dev_prod prod on prod.prod_id = device.prod_id and prod.is_delete = 0 ${ew.customSqlSegment}")
    Page<XiotDevOfflineVo> page(Page<XiotDevOfflineVo> page, @Param(Constants.WRAPPER) QueryWrapper<XiotDevOfflineVo> qw);

}
