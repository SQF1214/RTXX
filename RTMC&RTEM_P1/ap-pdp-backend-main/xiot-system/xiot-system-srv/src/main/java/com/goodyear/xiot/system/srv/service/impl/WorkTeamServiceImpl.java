package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.api.model.vo.TeamChangeLogVo;
import com.goodyear.xiot.system.srv.entity.WorkTeam;
import com.goodyear.xiot.system.srv.mapper.system.WorkTeamMapper;
import com.goodyear.xiot.system.srv.service.WorkTeamService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 工作组管理表 服务实现类
 * </p>
 */
@Slf4j
@Service
public class WorkTeamServiceImpl extends ServiceImpl<WorkTeamMapper, WorkTeam> implements WorkTeamService {

    @Autowired // NOSONAR
    private WorkTeamMapper workTeamMapper;

    @Override
    public Page<WorkTeam> pageByData(Page<WorkTeam> page, String search) {
        return workTeamMapper.pageByData(page,search);
    }
    @Override
    public List<TeamChangeLogVo> getTeamWorkTime(LocalDateTime startTime, LocalDateTime endTime){
        return workTeamMapper.getTeamWorkTime(startTime,endTime);
    }
}