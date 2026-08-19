package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotSystemRoleMenuService;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.XiotSystemMenuVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemRoleVo;
import com.goodyear.xiot.system.constant.XiotSystemConstant;
import com.goodyear.xiot.system.srv.entity.XiotSystemMenu;
import com.goodyear.xiot.system.srv.entity.XiotSystemRole;
import com.goodyear.xiot.system.srv.entity.XiotSystemRoleMenu;
import com.goodyear.xiot.system.srv.entity.XiotSystemUserRole;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemRoleMapper;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemRoleMenuMapper;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemUserRoleMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemRoleMenuService;
import com.goodyear.xiot.system.srv.service.XiotSystemRoleService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * <p>
 * 角色表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Service
public class XiotSystemRoleServiceImpl extends ServiceImpl<XiotSystemRoleMapper, XiotSystemRole> implements XiotSystemRoleService {

    @Resource
    private XiotSystemRoleMenuMapper roleMenuMapper;
    @Resource
    private XiotSystemUserRoleMapper userRoleMapper;
    @Resource
    private XiotSystemRoleMapper roleMapper;
    @Resource
    private XiotSystemRoleMenuService roleMenuService;



    @Override
    public void addRole(XiotSystemRole role) {

        //校验
        this.roleExists(role);
        this.roleHaveMenu(role);

        //保存角色
        this.save(role);

        //保存角色和菜单关联关系
        saveRoleMenu(role);
    }


    @Override
    public void updateRole(XiotSystemRole role) {
        //校验
        //不允许租户对超级管理员角色进行改动
        if(BizContext.getTenantId() != 1 && this.getById(role.getRoleId()).getName().equals(XiotSystemConstant.TENANT_ROLE)){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_ROLE_NOT_ALLOWED);
        }
        this.roleExists(role);
        this.roleHaveMenu(role);

        //更新角色
        this.updateById(role);

        //删除原来的角色和菜单关联关系
        roleMenuService.remove(new QueryWrapper<XiotSystemRoleMenu>().lambda().eq(XiotSystemRoleMenu::getRoleId,role.getRoleId()));
        //保存角色和菜单关联关系
        saveRoleMenu(role);
    }

    @Override
    public Page<XiotSystemRoleVo> getVOList(Page<XiotSystemRole> page, String keyword) {
        QueryWrapper<XiotSystemRole> queryWrapper=new QueryWrapper<>();
        if (keyword!=null && keyword.length()>0){
            queryWrapper.lambda().like(XiotSystemRole::getName,keyword);
        }

        Page<XiotSystemRole> rolePage=this.page(page,queryWrapper);


        Page voPage=new Page();

        BeanCopyUtil.copyProperties(rolePage,voPage);

        List<XiotSystemRoleVo> voList=BeanCopyUtil.copyListProperties(rolePage
                .getRecords(),XiotSystemRoleVo::new);
        voPage.setRecords(voList);

        return voPage;
    }

    @Override
    public List<XiotSystemRoleVo> getVoListByUserId(Long userId, Boolean needMenu) {
        List<XiotSystemRoleVo> voList=this.getVoListByUserId(userId);
        if (needMenu) {
            for (XiotSystemRoleVo roleVo : voList) {
                roleVo.setMenuInfos(getMenuInfosByRoleId(roleVo.getRoleId()));
            }
        }
        return voList;
    }

    @Override
    public void delete(Long roleId) {

        //不允许租户对超级管理员角色进行改动
        if(BizContext.getTenantId() != 1 && this.getById(roleId).getName().equals(XiotSystemConstant.TENANT_ROLE)){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_ROLE_NOT_ALLOWED);
        }

        //该角色已被用户绑定，不允许删除
        int count = userRoleMapper.selectCount(new QueryWrapper<XiotSystemUserRole>().lambda().eq(XiotSystemUserRole::getRoleId,roleId));
        if (count > 0){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_ROLE_HAVEUSER);
        }

        //删除角色
        this.removeById(roleId);

        //删除原来的角色和菜单关联关系
        roleMenuService.remove(new QueryWrapper<XiotSystemRoleMenu>().lambda().eq(XiotSystemRoleMenu::getRoleId,roleId));
    }

    @Override
    public List<XiotSystemMenuVo> getMenuInfosByRoleId(Long roleId) {
        return roleMenuService.getLoginMenuListByRoleId(roleId);
    }

    @Override
    public List<XiotSystemRoleVo> getLoginRoleListById(Long userId, boolean needMenu) {
        long start=System.currentTimeMillis();
        List<XiotSystemRoleVo> voList=this.getVoListByUserId(userId);
        long end=System.currentTimeMillis();
        log.debug("获取用户角色列表:"+String.valueOf(end-start)+"，数据量:"+voList.size());
        start=end;
        if (needMenu) {
            for (XiotSystemRoleVo roleVo : voList) {
                roleVo.setMenuInfos(getLoginMenuInfosByRoleId(roleVo.getRoleId()));
                end=System.currentTimeMillis();
                log.debug("单角色构建花费:"+String.valueOf(end-start));
                start=end;
            }
        }
        return voList;
    }

    /**
     * 保存角色和菜单关联关系
     * @param role
     * @return
     */
    private void saveRoleMenu(XiotSystemRole role) {
        List<XiotSystemRoleMenu> roleMenuList = new ArrayList<>();
        for (XiotSystemMenu menu : role.getMenuInfos()){
            XiotSystemRoleMenu roleMenu = new XiotSystemRoleMenu();
            roleMenu.setRoleId(role.getRoleId());
            roleMenu.setMenuId(menu.getMenuId());
            roleMenuList.add(roleMenu);
        }
        roleMenuService.saveBatch(roleMenuList);
    }

    private List<XiotSystemRoleVo> getVoListByUserId(Long userId) {
        List<XiotSystemRole>  roleList = roleMapper.getRoleListByUserId(userId);
        List<XiotSystemRoleVo> roleVoList = BeanCopyUtil.copyListProperties(roleList, XiotSystemRoleVo::new);
        return roleVoList;
    }

    private List<XiotSystemMenuVo> getLoginMenuInfosByRoleId(Long roleId) {
        return roleMenuService.getLoginMenuListByRoleId(roleId);
    }

    private void roleHaveMenu(XiotSystemRole rulevo){
        if (rulevo.getMenuInfos() == null || rulevo.getMenuInfos().size()==0){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_ROLE_NO_MENU);
        }
    }

    private void roleExists(XiotSystemRole role) {

        //不允许租户新增名称为"tenant"的角色
        if(BizContext.getTenantId() != 1 && role.getName().equals(XiotSystemConstant.TENANT_ROLE)){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_ROLE_EXISTED);
        }

        //正则，角色编码只能为字母或数字
        String pattern = "^[A-Za-z0-9_]+$";
        if(!Pattern.matches(pattern, role.getName())){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_ROLE_WRONG_FORMAT);
        }

        //角色名称已存在
        QueryWrapper<XiotSystemRole> queryWrapper=new QueryWrapper<XiotSystemRole>();
        queryWrapper.lambda().eq(XiotSystemRole::getName,role.getName());
        List<XiotSystemRole> roleList=this.list(queryWrapper);
        if (roleList.size()>0){
            //当修改角色时未修改角色名判断：数据库中只有一条role的roleName与原roleName相等
            if(!(roleList.size()==1&& Objects.equals(roleList.get(0).getRoleId(), role.getRoleId()))){
                throw new BusinessException(SystemErrorCodeEnum.SYSTEM_ROLE_DUPLICATENAME);
            }

        }
    }

    @Override
    public List<XiotSystemRole> getRoleListByUserId(Long userId) {
        return roleMapper.getRoleListByUserId(userId);
    }

    @Override
    public List<XiotSystemRole> getRoleListByUserIdList(List<Long> userIdList) {
        return roleMapper.getRoleListByUserIdList(userIdList);
    }
}
