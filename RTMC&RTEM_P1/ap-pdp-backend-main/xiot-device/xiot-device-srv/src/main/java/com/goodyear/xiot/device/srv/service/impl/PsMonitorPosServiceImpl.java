

package com.goodyear.xiot.device.srv.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.service.PsMonitorPosService;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPageReqVo;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPosVo;
import com.goodyear.xiot.device.srv.base.dto.PosExportDto;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
import com.goodyear.xiot.device.srv.entity.XiotDevTagRel;
import com.goodyear.xiot.device.srv.mapper.PsMonitorPosMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagRelMapper;
import com.goodyear.xiot.device.srv.service.PsMonitorPosService;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * <p>
 * 设备检测点位表 服务实现类
 * </p>
 *
 * @author 余卫青
 * @since 2023-09-11
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class PsMonitorPosServiceImpl extends ServiceImpl<PsMonitorPosMapper, PsMonitorPos> implements PsMonitorPosService {
    @Resource
    private PsMonitorRangeService rangeService;
    @Resource
    private XiotDevTagRelMapper tagRelMapper;

    @Override
    public List<PosExportDto> getExportPos(PsMonitorPageReqVo reqVo) {
        QueryWrapper<PsMonitorPos> query = Wrappers.query();
        query.eq("pos.is_delete", DeviceConstant.NOT_DELETE);
        if (reqVo.getMonitorRangeId() != null) {
            Set<PsMonitorRange> temp = rangeService.getChildRange(reqVo.getMonitorRangeId());
            Set<Long> rangeIds = temp.stream().map(PsMonitorRange::getMonitorRangeId).collect(Collectors.toSet());
            if (rangeIds.size() == 0) return Collections.emptyList();
            query.in("pos.monitor_range_id", rangeIds);
        }
        query.in(CollectionUtils.isNotEmpty(reqVo.getSystemtype()), "range3.range_type", reqVo.getSystemtype());
        LambdaQueryWrapper<PsMonitorPos> wrapper = query.lambda()
                .and(StrUtil.isNotEmpty(reqVo.getKeyword()), t -> {
                    t.like(PsMonitorPos::getPosName, reqVo.getKeyword()).or().like(PsMonitorPos::getPosId, reqVo.getKeyword());
                })
                .like(StrUtil.isNotEmpty(reqVo.getPosName()), PsMonitorPos::getPosName, reqVo.getPosName());
        List<PosExportDto> exportPos = this.baseMapper.getExportPos(wrapper);
        for (int i = 0; i < exportPos.size(); i++) {
            //设置序号信息
            exportPos.get(i).setId(i + 1);
        }
        return exportPos;
    }

    @Override
    public Page<PsMonitorPosVo> page(Page<PsMonitorPos> page, PsMonitorPageReqVo reqVo) {
        QueryWrapper<PsMonitorPos> query = Wrappers.query();
        if (reqVo.getMonitorRangeId() != null) {
            Set<PsMonitorRange> temp = rangeService.getChildRange(reqVo.getMonitorRangeId());
            Set<Long> rangeIds = temp.stream().map(PsMonitorRange::getMonitorRangeId).collect(Collectors.toSet());
            if (rangeIds.size() == 0) new Page<>(page.getCurrent(), page.getSize());
            query.in("pos.monitor_range_id", rangeIds);
        }
        query.in(CollectionUtils.isNotEmpty(reqVo.getSystemtype()), "ps_monitor_range.range_type", reqVo.getSystemtype());
        query.eq("pos.is_delete", DeviceConstant.NOT_DELETE);
        LambdaQueryWrapper<PsMonitorPos> wrapper = query.lambda()
                .and(StrUtil.isNotEmpty(reqVo.getKeyword()), t -> {
                    t.like(PsMonitorPos::getPosName, reqVo.getKeyword()).or().like(PsMonitorPos::getPosId, reqVo.getKeyword());
                })
                .like(StrUtil.isNotEmpty(reqVo.getPosName()), PsMonitorPos::getPosName, reqVo.getPosName());
        if (CollectionUtils.isNotEmpty(reqVo.getTagIds())) {
            List<String> posIds = tagRelMapper.getRelIds(Wrappers.<XiotDevTagRel>query().eq("tag_type", "pos").in("tagrel.tag_id", reqVo.getTagIds()));
            if (CollUtil.isEmpty(posIds)) return new Page<>(page.getCurrent(), page.getSize());
            query.in("pos.pos_id", posIds);
        }
        if (reqVo.getInTagId() != null) {
            List<String> posIds = tagRelMapper.getRelIds(Wrappers.<XiotDevTagRel>query().eq("tag_type", "pos").eq("tagrel.tag_id", reqVo.getInTagId()));
            if (CollUtil.isEmpty(posIds)) return new Page<>(page.getCurrent(), page.getSize());
            query.in("pos.pos_id", posIds);
        }
        if (reqVo.getNotInTagId() != null) {
            List<String> posIds = tagRelMapper.getRelIds(Wrappers.<XiotDevTagRel>query().eq("tag_type", "pos").eq("tagrel.tag_id", reqVo.getNotInTagId()));
            if (CollUtil.isNotEmpty(posIds)) {
                query.notIn("pos.pos_id", posIds);
            }
        }
        query.orderByDesc("pos.create_time");
        return this.baseMapper.getPage(page, wrapper);
    }
}
