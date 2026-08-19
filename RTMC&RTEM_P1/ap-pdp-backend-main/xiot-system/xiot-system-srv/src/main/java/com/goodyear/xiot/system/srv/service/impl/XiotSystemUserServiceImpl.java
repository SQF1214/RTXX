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
import com.goodyear.xiot.system.srv.entity.XiotSystemUser;
import com.goodyear.xiot.system.srv.entity.XiotSystemUserRole;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemMenuMapper;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemUserMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemDepartmentService;
import com.goodyear.xiot.system.srv.service.XiotSystemRoleService;
import com.goodyear.xiot.system.srv.service.XiotSystemUserRoleService;
import com.goodyear.xiot.system.srv.service.XiotSystemUserService;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.department.entity.XiotSystemDepartment;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 用户信息表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Slf4j
@Service
public class XiotSystemUserServiceImpl extends ServiceImpl<XiotSystemUserMapper, XiotSystemUser> implements XiotSystemUserService {

    @Autowired // NOSONAR
    private XiotSystemDepartmentService departmentService;
    @Autowired // NOSONAR
    private XiotSystemRoleService roleService;
    @Autowired // NOSONAR
    private XiotSystemUserRoleService userRoleService;
    @Resource
    private XiotSystemMenuMapper menuMapper;
    @Autowired // NOSONAR
    private  XiotSystemUserMapper userMapper;

    private Map<Long,XiotSystemUser> cacheUsers=new HashMap<>();

    @Override
    public List<XiotSystemUserVo> getListByDeptId(Long deptId,String search) {
        LambdaQueryWrapper<XiotSystemUser> queryWrapper = new QueryWrapper<XiotSystemUser>().lambda();
        if(deptId!=null && deptId>0){
            queryWrapper.eq(XiotSystemUser::getDepartmentId,deptId);
        }
        if(StringUtils.isNotBlank(search)){
            queryWrapper.like(XiotSystemUser::getUsername,search).or().like(XiotSystemUser::getMail,search);
        }
        List<XiotSystemUser> userList = this.list(queryWrapper);//条件查询用户信息
        List<XiotSystemUserVo> userVoList = new ArrayList<>();
        if(userList.size()>0){
            for(XiotSystemUser user : userList){
                XiotSystemUserVo userVo=new XiotSystemUserVo();
                if (user.getDepartmentId()!=null &&  user.getDepartmentId()>=0){
                    BeanCopyUtil.copyProperties(user,userVo);
                    if (user.getDepartmentId()!=null &&  user.getDepartmentId()>=0){
                        XiotSystemDepartment department = departmentService.getById(user.getDepartmentId());
                        XiotSystemDepartmentVo departmentVo = new XiotSystemDepartmentVo();
                        BeanCopyUtil.copyProperties(department,departmentVo);
                        userVo.setDepartmentVo(departmentVo);
                    }
                }
                userVo.setRoleList(roleService.getVoListByUserId(user.getUserId(), false));
                userVoList.add(userVo);
            }
        }
        return userVoList;
    }
    @Override
    public List<String> getMailByRoleNames(List<String> roleNames) {
        List<String>  mails = userMapper.getMailByRoleNames(roleNames);
        return mails;
    }

    @Override
    public List<String> getMailByRoleNameAndLogin(List<String> roleNames) {
        List<String>  mails = userMapper.getMailByRoleNameAndLogin(roleNames);
        return mails;
    }

    @Override
    public XiotSystemUser simpleInfoById(Long userId) {
        if (cacheUsers.containsKey(userId)){
            return cacheUsers.get(userId);
        }
        XiotSystemUser user=this.getOne(new QueryWrapper<XiotSystemUser>().lambda().eq(XiotSystemUser::getUserId,userId));
        cacheUserInMemory(user);
        return user;
    }

    private void cacheUserInMemory(XiotSystemUser user){
        if (user==null) return;
        cacheUsers.put(user.getUserId(),user);
    }

    /**
     * 添加用户（老版本已经存在的，目前也正在使用，为前端提供添加用户接口的方法）
     * @param userVo
     * @return
     */
    @Override
    @Transactional
    public int addUser(XiotSystemUserVo userVo) {

        //用户名、手机号、邮箱的重复交验
        userCanAdd(userVo.getUsername(),userVo.getMobile(),userVo.getMail());

        XiotSystemUser user=new XiotSystemUser();
        BeanCopyUtil.copyProperties(userVo,user);
        //部门信息
        if (userVo.getDepartmentVo()!=null){
            log.info("保存部门");
            user.setDepartmentId(userVo.getDepartmentVo().getDepartmentId());
        }
        log.info("保存用户");
        this.save(user);
        //角色信息
        if (userVo.getRoleList()!=null){
            log.info("处理权限:"+userVo.getRoleList());
            if (userVo.getRoleList().size()>0){
                for (XiotSystemRoleVo roleVo:userVo.getRoleList()){
                    XiotSystemUserRole adminRole=new XiotSystemUserRole();
                    adminRole.setUserId(user.getUserId());
                    adminRole.setRoleId(roleVo.getRoleId());
                    userRoleService.save(adminRole);
                }
            }
        }
        cacheUserInMemory(user);
        return 1;
    }

    /**
     * 添加用户（用于为其他微服务模块提供"添加用户"的RPC接口）
     * 20240308，为项目需求增加的方法，从上面的addUser方法改造而来，该方法用于为其他微服务模块提供"添加用户"的RPC接口，
     * 截止代码提交时间，因为老版本的addUser方法经过代码迁移和多次版本变更，已经不够优雅，但为了避免前端接口产生不必要的问题，暂不考虑将这两个方法合并
     * @param user
     * @param roleIdList
     * @return
     */
    @Override
    @Transactional
    public XiotSystemUser addUser(XiotSystemUser user, List<Long> roleIdList) {

        //用户名、手机号、邮箱的重复交验
        userCanAdd(user.getUsername(),user.getMobile(),user.getMail());

        //保存用户信息
        this.save(user);

        //角色信息
        for(Long roleId : roleIdList){
            XiotSystemUserRole adminRole=new XiotSystemUserRole();
            adminRole.setUserId(user.getUserId());
            adminRole.setRoleId(roleId);
            userRoleService.save(adminRole);
        }

        return user;
    }

    @Override
    @Transactional
    public int updateUser(XiotSystemUserVo userVo) {

        //用户名、手机号、邮箱的重复交验
        this.userCanUpdate(userVo.getUserId(),userVo.getUsername(),userVo.getMobile(),userVo.getMail());

        XiotSystemUser user=new XiotSystemUser();
        BeanCopyUtil.copyProperties(userVo,user);
        //部门信息
        if (userVo.getDepartmentVo()!=null){
            user.setDepartmentId(userVo.getDepartmentVo().getDepartmentId());
        }
        this.updateById(user);

        //角色
        if (userVo.getRoleList()!=null && userVo.getRoleList().size()>0){

            if(this.getById(user.getUserId()).getIsDefault()){//如果用户为默认用户，则不允许修改角色
                throw new BusinessException(SystemErrorCodeEnum.SYSTEM_ROLE_UPDATE_IS_NOT_ALLOWE);
            }

            QueryWrapper<XiotSystemUserRole> removeWrapper= new QueryWrapper<XiotSystemUserRole>();
            removeWrapper.lambda().eq(XiotSystemUserRole::getUserId,user.getUserId());
            userRoleService.remove(removeWrapper);
            for (XiotSystemRoleVo roleVo:userVo.getRoleList()){
                XiotSystemUserRole adminRole=new XiotSystemUserRole();
                adminRole.setUserId(user.getUserId());
                adminRole.setRoleId(roleVo.getRoleId());
                userRoleService.save(adminRole);
            }

        }

        cacheUserInMemory(user);

        return 1;
    }

    @Override
    public int deleteUserById(Long userId) {
        log.info("删除用户:"+userId);
        this.removeById(userId);
        QueryWrapper<XiotSystemUserRole> removeWrapper= new QueryWrapper<XiotSystemUserRole>();
        removeWrapper.lambda().eq(XiotSystemUserRole::getUserId, userId);
        userRoleService.remove(removeWrapper);
        return 1;
    }

    @Override
    public XiotSystemUserVo getUserDetail(Long userId) {
        log.info("获取用户详情:"+userId);
        XiotSystemUser user=this.simpleInfoById(userId);
        XiotSystemUserVo userVo=new XiotSystemUserVo();
        BeanCopyUtil.copyProperties(user,userVo);

        if (user.getDepartmentId()!=null &&  user.getDepartmentId()>=0){
            XiotSystemDepartment department = departmentService.getById(user.getDepartmentId());
            XiotSystemDepartmentVo departmentVo = new XiotSystemDepartmentVo();
            BeanCopyUtil.copyProperties(department,departmentVo);
            userVo.setDepartmentVo(departmentVo);
        }

        userVo.setRoleList(roleService.getVoListByUserId(user.getUserId(), true));
        Set<Long> roleIds = userVo.getRoleList().stream().map(XiotSystemRoleVo::getRoleId).collect(Collectors.toSet());
        userVo.setPermissions(menuMapper.getButtonPermsByRoleId(roleIds));
        return userVo;
    }



    @Override
    @Transactional
    public int resetPasswordByIds(ArrayList<Long> userIds) {
        log.info("重置密码:"+userIds);
        int count=0;
        if(BizContext.getTenantId() != 1){
            for(Long userId : userIds){
                this.update(Wrappers.<XiotSystemUser>lambdaUpdate().set(XiotSystemUser::getPassword, SecureUtil.md5(XiotSystemConstant.DEFAULT_PW)).eq(XiotSystemUser::getUserId, userId));
                count++;
            }
        }else{
            for(Long userId : userIds){
                userMapper.changePassword(userId, SecureUtil.md5(XiotSystemConstant.DEFAULT_PW));
                count++;
            }
        }

        return count;
    }

    @Override
    public int disableByIds(ArrayList<Long> userIds) {
        int count=0;
        List<XiotSystemUser> users =this.listByIds(userIds);
        for(XiotSystemUser user : users){
            user.setStatus(false);
            this.updateById(user);
            count++;
        }
        return count;

    }

    @Override
    public int enableByIds(ArrayList<Long> userIds) {
        int count=0;
        List<XiotSystemUser> users =this.listByIds(userIds);
        for(XiotSystemUser user : users){
            user.setStatus(true);
            this.updateById(user);
            count++;
        }
        return count;

    }

    @Override
    public void userCanAdd(String username, String mobile, String mail) {

        List<XiotSystemUser> userList = userMapper.getAll();

        userList.forEach(user -> {
            if(user.getUsername().equals(username)){
                throw new BusinessException(SystemErrorCodeEnum.SYSTEM_USER_DUPLINAME);
            }

            //因为某些项目无法获取用户手机号，或者不需要用户手机号，所以允许为空，为空时不计入重复校验
            if(!StringUtil.isEmpty(user.getMobile()) && user.getMobile().equals(mobile)){
                throw new BusinessException(SystemErrorCodeEnum.SYSTEM_USER_MOBILE_EXISTS);
            }

            //因为某些项目无法获取用户邮箱，或者不需要用户邮箱，所以允许为空，为空时不计入重复校验
            if(!StringUtil.isEmpty(user.getMail()) && user.getMail().equals(mail)){
                throw new BusinessException(SystemErrorCodeEnum.SYSTEM_USER_MAIL_EXISTS);
            }
        });
    }

    @Override
    public void userCanUpdate(Long userId, String username, String mobile, String mail) {

        if (userId==null){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_USER_NOTEXISTS);
        }

        List<XiotSystemUser> userList = userMapper.getAll();

        userList.forEach(user -> {
            if(user.getUsername().equals(username) && !userId.equals(user.getUserId())){
                throw new BusinessException(SystemErrorCodeEnum.SYSTEM_USER_DUPLINAME);
            }

            //因为某些项目无法获取用户手机号，或者不需要用户手机号，所以允许为空，为空时不计入重复校验
            if(!StringUtil.isEmpty(user.getMobile()) && (user.getMobile().equals(mobile) && !userId.equals(user.getUserId()))){
                throw new BusinessException(SystemErrorCodeEnum.SYSTEM_USER_MOBILE_EXISTS);
            }

            //因为某些项目无法获取用户邮箱，或者不需要用户邮箱，所以允许为空，为空时不计入重复校验
            if(!StringUtil.isEmpty(user.getMail()) && (user.getMail().equals(mail) && !userId.equals(user.getUserId()))){
                throw new BusinessException(SystemErrorCodeEnum.SYSTEM_USER_MAIL_EXISTS);
            }
        });
    }

    @Override
    public String getNameById(Long userId) {
        XiotSystemUser user= cacheUsers.get(userId);
        if (user==null){
            user=this.getOne(new QueryWrapper<XiotSystemUser>().lambda().in(XiotSystemUser::getUserId,userId));
            cacheUserInMemory(user);
        }

        return user!=null?user.getUsername():null;
    }

    @Override
    public Page<XiotSystemUserVo> getUserPage(Page param, QueryWrapper queryWrapper) {
        Page<XiotSystemUser> userpage=this.page(param,queryWrapper);
        return SystemBaseController.copyPage(userpage,XiotSystemUserVo::new);


    }

    /**
     * 获取全部用户信息（全表扫描，不匹配tenantId）
     * @return
     */
    @Override
    public List<XiotSystemUser> getAll() {
        return userMapper.getAll();
    }

    /**
     * 根据用户名获取用户信息（全表扫描，不匹配tenantId）
     * @return
     */
    @Override
    public XiotSystemUser getByUserNameFromAll(String userName) {
        return userMapper.getByUserNameFromAll(userName);
    }

    /**
     * 根据租户id获取默认用户（全表扫描，不匹配tenantId）
     *
     * @param tenantId
     * @return
     */
    @Override
    public XiotSystemUser getDefaultUserByTenantId(Long tenantId) {
        return userMapper.getDefaultUserByTenantId(tenantId);
    }

    @Override
    public void updateLoginInfoById(Long userId, LocalDateTime loginTime) {
         userMapper.updateLoginInfoById(userId, loginTime);
    }

    /**
     * 根据用户名获取用户信息（全表扫描，不匹配tenantId）
     * @return
     */
    @Override
    public Map<Long, String> getUserIdUsernameMap(List<Long> userIds) {
        List<Map<String, Object>> resultList = userMapper.selectUserIdUsernameMap(userIds);
        Map<Long, String> resultMap = new HashMap<>();
        for (Map<String, Object> row : resultList) {
            Long id = ((Number) row.get("id")).longValue();
            String username = (String) row.get("username");
            resultMap.put(id, username);
        }
        return resultMap;
    }
}
