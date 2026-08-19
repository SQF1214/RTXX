package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.vo.TeamChangeLogVo;
import com.goodyear.xiot.system.srv.entity.WorkTeam;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 工作班组管理 服务类
 * </p>
 *
 */
public interface WorkTeamService extends IService<WorkTeam> {

    Page<WorkTeam> pageByData(Page<WorkTeam> page,String search);

    List<TeamChangeLogVo> getTeamWorkTime(LocalDateTime startTime, LocalDateTime endTime);
}
