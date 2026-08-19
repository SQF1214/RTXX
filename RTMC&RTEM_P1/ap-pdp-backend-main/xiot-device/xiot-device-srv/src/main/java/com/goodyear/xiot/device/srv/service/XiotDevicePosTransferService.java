package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.vo.PosTransAddVo;
import com.goodyear.xiot.device.srv.entity.XiotDevicePosTransfer;

/**
 * <p>
 * 设备点位迁移记录表 服务类
 * </p>
 *
 * @author 余卫青
 * @since 2024-01-03
 */
public interface XiotDevicePosTransferService extends IService<XiotDevicePosTransfer> {
    R<XiotDevicePosTransfer> create(PosTransAddVo addVo);

}
