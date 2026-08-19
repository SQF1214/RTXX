package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.srv.entity.WorkTeamUser;


/**
 * <p>
 * 班组人员对应表 服务类
 * </p>
 *
 */
public interface WorkTeamUserService extends IService<WorkTeamUser> {

    Page<WorkTeamUser> selectPage(Page<WorkTeamUser> page,WorkTeamUser teamUser );
}
