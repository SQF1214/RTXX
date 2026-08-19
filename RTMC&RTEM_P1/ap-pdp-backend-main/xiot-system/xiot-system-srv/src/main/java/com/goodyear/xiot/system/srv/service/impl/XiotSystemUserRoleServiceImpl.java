package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.srv.entity.XiotSystemUserRole;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemUserRoleMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemUserRoleService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 角色信息表 用来存放用户都拥有的角色信息 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Service
public class XiotSystemUserRoleServiceImpl extends ServiceImpl<XiotSystemUserRoleMapper, XiotSystemUserRole> implements XiotSystemUserRoleService {

}
