package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPageReqVo;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPosVo;
import com.goodyear.xiot.device.srv.base.dto.PosExportDto;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;

import java.util.List;

/**
 * <p>
 * 设备检测点位表 服务类
 * </p>
 *
 * @author 余卫青
 * @since 2023-09-11
 */
public interface PsMonitorPosService extends IService<PsMonitorPos> {
    List<PosExportDto> getExportPos(PsMonitorPageReqVo reqVo);

    Page<PsMonitorPosVo> page(Page<PsMonitorPos> page, PsMonitorPageReqVo reqVo);


}
