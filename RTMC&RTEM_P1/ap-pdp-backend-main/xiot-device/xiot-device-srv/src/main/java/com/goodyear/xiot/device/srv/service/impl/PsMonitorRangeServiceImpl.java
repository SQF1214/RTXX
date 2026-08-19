

package com.goodyear.xiot.device.srv.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import com.goodyear.xiot.base.utils.BeanCopiers;
import com.goodyear.xiot.device.api.model.dto.RangeExportDto;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPageReqVo;
import com.goodyear.xiot.device.srv.entity.PsMonitorRange;
import com.goodyear.xiot.device.srv.mapper.PsMonitorRangeMapper;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import com.goodyear.xiot.device.srv.web.share.vo.RangeVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * <p>
 * 设备检测片区表 服务实现类
 * </p>
 *
 * @author 余卫青
 * @since 2023-09-11
 */
@Service
@Transactional(rollbackFor = Exception.class)
@Slf4j
public class PsMonitorRangeServiceImpl extends ServiceImpl<PsMonitorRangeMapper, PsMonitorRange> implements PsMonitorRangeService {

    @Override
    public List<RangeVo> getRangeData(PsMonitorPageReqVo reqVo) {
        List<PsMonitorRange> rangeList = list(Wrappers.<PsMonitorRange>lambdaQuery()
                .in(CollectionUtil.isNotEmpty(reqVo.getSystemtype()), PsMonitorRange::getRangeType, reqVo.getSystemtype())
                .ne(PsMonitorRange::getRangeParentId, PsMonitorRangeService.PARENT_RANGE_ID));
        return BeanCopiers.copyWithCollection(rangeList, RangeVo::new);
    }

    @Override
    public PsMonitorRange getRootRange(Long rangeId) {
        int i = 4;
        while (i != 0) {
            PsMonitorRange psMonitorRange = this.baseMapper.selectById(rangeId);
            // 父节点为0 代表是片区根节点
            if (psMonitorRange.getRangeParentId().equals(PARENT_RANGE_ID)) return psMonitorRange;
            else {
                rangeId = psMonitorRange.getRangeParentId();
                i--;
            }
        }
        throw new IllegalStateException("未找到片区根节点，请检查系统数据");
    }

    /**
     * 获取某个rangeId下所有的子片区，包括子孙
     *
     * @param rangeId
     * @return
     */
    @Override
    public Set<PsMonitorRange> getChildRange(Long rangeId) {
        Set<PsMonitorRange> result = new HashSet<>();
        Set<PsMonitorRange> childRange = getChildRange(rangeId, result);
        childRange.add(this.getById(rangeId));
        return childRange;
    }

    public Set<PsMonitorRange> getChildRange(Long rangeId, Set<PsMonitorRange> result) {
        List<PsMonitorRange> ranges = this.baseMapper.selectList(Wrappers.<PsMonitorRange>lambdaQuery().eq(PsMonitorRange::getRangeParentId, rangeId));
        for (PsMonitorRange range : ranges) {
            List<PsMonitorRange> temp = this.baseMapper.selectList(Wrappers
                    .<PsMonitorRange>lambdaQuery().eq(PsMonitorRange::getRangeParentId, range.getMonitorRangeId()));
            if (temp != null && temp.size() > 0) {
                result.addAll(temp);
                temp.forEach(e -> getChildRange(e.getMonitorRangeId(), result));
            }
        }
        result.addAll(ranges);
        return result;
    }


    public void getChildRange(RangeVo parent) {
        List<RangeVo> ranges = this.baseMapper.selectByRangeParentId(parent.getMonitorRangeId());
        parent.setChildRanges(ranges);
        for (RangeVo range : ranges) {
            List<RangeVo> temp = this.baseMapper.selectByRangeParentId(range.getMonitorRangeId());
            if (temp != null && temp.size() > 0) {
                range.setChildRanges(temp);
                temp.forEach(e -> getChildRange(e));
            }
        }
    }

    @Override
    public List<RangeVo> listRange(String systemtype) {
        List<RangeVo> rangeList = this.baseMapper.listByType(Wrappers.<PsMonitorRange>lambdaQuery()
                .eq(PsMonitorRange::getRangeParentId, PsMonitorRangeService.PARENT_RANGE_ID)
                .eq(PsMonitorRange::getRangeType, systemtype));
        RangeVo psMonitorRange = rangeList.get(0);
        getChildRange(psMonitorRange);
        return rangeList.get(0).getChildRanges();
    }


    @Override
    public void updateRangeType() {
        List<PsMonitorRange> rootRanges = this.baseMapper.selectList(Wrappers.<PsMonitorRange>lambdaQuery().eq(PsMonitorRange::getRangeParentId, PARENT_RANGE_ID));
        for (PsMonitorRange rootRange : rootRanges) {
            Set<Long> childRangeIds = getChildRange(rootRange.getMonitorRangeId()).stream().map(PsMonitorRange::getMonitorRangeId).collect(Collectors.toSet());
            childRangeIds.add(rootRange.getMonitorRangeId());
            LambdaUpdateWrapper<PsMonitorRange> uw = Wrappers.<PsMonitorRange>lambdaUpdate()
                    .set(PsMonitorRange::getRangeType, rootRange.getRangeType())
                    .in(PsMonitorRange::getMonitorRangeId, childRangeIds);
            update(uw);
        }
        log.info("片区排水类型全部更新完成");
    }

    @Override
    public List<RangeExportDto> getExportRange(String rangeType) {
        List<RangeExportDto> exportRanges = this.baseMapper.getExportRange(rangeType);
        for (int i = 0; i < exportRanges.size(); i++) {
            //设置序号信息
            exportRanges.get(i).setId(i + 1);
        }
        return exportRanges;
    }


}
