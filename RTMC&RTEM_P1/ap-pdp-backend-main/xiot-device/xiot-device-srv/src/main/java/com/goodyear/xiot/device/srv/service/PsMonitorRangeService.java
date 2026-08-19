package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.api.model.dto.RangeExportDto;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPageReqVo;
import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
import com.goodyear.xiot.device.srv.web.share.vo.RangeVo;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * 设备检测片区表 服务类
 * </p>
 *
 * @author 余卫青
 * @since 2023-09-11
 */
public interface PsMonitorRangeService extends IService<PsMonitorRange> {
    Long PARENT_RANGE_ID = 0L;

    List<RangeVo> getRangeData(PsMonitorPageReqVo reqVo);

    /**
     * 获取指定片区的根片区
     *
     * @param rangeId
     * @return
     */
    PsMonitorRange getRootRange(Long rangeId);

    /**
     * 返回指定片区的所有子孙片区
     *
     * @param rangeId
     * @return
     */
    Set<PsMonitorRange> getChildRange(Long rangeId);

    /**
     * 返回指定片区类型的所有片区，级联格式
     *
     * @param systemtype
     * @return
     */
    List<RangeVo> listRange(String systemtype);

    /**
     * 将子片区的rangeType都更新成根节点定义的类型
     */
    void updateRangeType();

    List<RangeExportDto> getExportRange(String rangeType);
}
