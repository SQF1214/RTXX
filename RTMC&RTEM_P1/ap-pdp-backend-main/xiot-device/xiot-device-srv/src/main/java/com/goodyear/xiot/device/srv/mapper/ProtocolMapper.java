package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.vo.ProtocolVo;
import com.goodyear.xiot.device.srv.entity.XiotDevProtocol;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * 设备接入协议表 Mapper 接口
 * </p>
 *
 * @author 余卫青
 * @since 2023-10-27
 */
public interface ProtocolMapper extends BaseMapper<XiotDevProtocol> {
    @Select("select protocol.*, (select count(device.id) from xiot_dev_device device join xiot_dev_prod prod on device.prod_id = prod.prod_id where protocol.id = prod.protocol_id and device.is_delete = 0 and prod.is_delete = 0) device_sum from xiot_dev_protocol protocol")
    Page<ProtocolVo> getPage(Page<XiotDevProtocol> page);

}
