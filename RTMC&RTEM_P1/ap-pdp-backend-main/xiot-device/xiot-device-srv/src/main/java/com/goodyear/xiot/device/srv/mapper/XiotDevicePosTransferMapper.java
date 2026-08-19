package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.vo.PosTransVo;
import com.goodyear.xiot.device.srv.entity.XiotDevicePosTransfer;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * 设备点位迁移记录表 Mapper 接口
 * </p>
 *
 * @author 余卫青
 * @since 2024-01-03
 */
public interface XiotDevicePosTransferMapper extends BaseMapper<XiotDevicePosTransfer> {
    @Select("select pos_trans.*, device.dev_no, dev_name, prod_name from xiot_device_pos_transfer pos_trans join xiot_dev_device device on pos_trans.dev_id = device.id and device.is_delete = 0 join xiot_dev_prod prod on device.prod_id = prod.prod_id and prod.is_delete = 0  ${ew.customSqlSegment}")
    Page<PosTransVo> getAll(Page<PosTransVo> page,@Param(Constants.WRAPPER) Wrapper<PosTransVo> qw);

}
