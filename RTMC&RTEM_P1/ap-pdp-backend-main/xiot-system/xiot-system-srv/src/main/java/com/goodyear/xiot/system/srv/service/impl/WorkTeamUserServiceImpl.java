package com.goodyear.xiot.system.srv.service.impl;

import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDepartmentVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemRoleVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemUserVo;
import com.goodyear.xiot.system.constant.XiotSystemConstant;
import com.goodyear.xiot.system.srv.entity.TeamChangeLog;
import com.goodyear.xiot.system.srv.entity.WorkTeamUser;
import com.goodyear.xiot.system.srv.entity.XiotSystemUser;
import com.goodyear.xiot.system.srv.entity.XiotSystemUserRole;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.mapper.system.WorkTeamUserMapper;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemMenuMapper;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemUserMapper;
import com.goodyear.xiot.system.srv.service.*;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.department.entity.XiotSystemDepartment;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.apache.ibatis.annotations.Select;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 班组人员对应表 服务实现类
 * </p>
 *
 */
@Slf4j
@Service
public class WorkTeamUserServiceImpl extends ServiceImpl<WorkTeamUserMapper, WorkTeamUser> implements WorkTeamUserService {

    public Page<WorkTeamUser> selectPage(Page<WorkTeamUser> page, WorkTeamUser teamUser ){
        return baseMapper.selectPage(page,teamUser);
    }
}
