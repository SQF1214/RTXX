

package com.goodyear.xiot.device.srv.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.api.model.vo.XiotDevOfflineReqVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevOfflineReqVo2;
import com.goodyear.xiot.device.api.model.vo.XiotDevOfflineVo;
import com.goodyear.xiot.device.srv.entity.XiotDevOffline;
import com.goodyear.xiot.device.srv.mapper.XiotDevOfflineMapper;
import com.goodyear.xiot.device.srv.service.XiotDevOfflineService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;


/**
 * <p>
 * 设备离线记录表 服务实现类
 * </p>
 *
 * @author 余卫青
 * @since 2023-12-07
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class XiotDevOfflineServiceImpl extends ServiceImpl<XiotDevOfflineMapper, XiotDevOffline> implements XiotDevOfflineService {

    @Override
    public Page<XiotDevOfflineVo> pageByDateTime(XiotDevOfflineReqVo resqVo, Page<XiotDevOfflineVo> page) {
        QueryWrapper<XiotDevOfflineVo> qw = Wrappers.<XiotDevOfflineVo>query().and(StrUtil.isNotBlank(resqVo.getKeyword()), e -> e.like("device.dev_name", resqVo.getKeyword()).or().like("device.dev_no", resqVo.getKeyword())).orderByDesc("offline.create_time");
        Optional.ofNullable(resqVo.getStartDate()).ifPresent(e -> qw.ge("offline.create_time", e.plusHours(8)));
        Optional.ofNullable(resqVo.getEndDate()).ifPresent(e -> qw.lt("offline.create_time", e.plusHours(8)));
        return this.baseMapper.page(page, qw);
    }

    @Override
    public Page<XiotDevOfflineVo> pageByDate(XiotDevOfflineReqVo2 resqVo, Page<XiotDevOfflineVo> page) {
        QueryWrapper<XiotDevOfflineVo> qw = Wrappers.<XiotDevOfflineVo>query().and(StrUtil.isNotBlank(resqVo.getKeyword()), e -> e.like("device.dev_name", resqVo.getKeyword()).or().like("device.dev_no", resqVo.getKeyword())).orderByDesc("offline.create_time");
        Optional.ofNullable(resqVo.getStartDate()).ifPresent(e -> qw.ge("offline.create_time", LocalDateTime.of(e, LocalTime.MIN)));
        Optional.ofNullable(resqVo.getEndDate()).ifPresent(e -> qw.lt("offline.create_time", LocalDateTime.of(e, LocalTime.MAX)));
        return this.baseMapper.page(page, qw);
    }
}
