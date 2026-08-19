package com.goodyear.xiot.system.srv.web.frontend.user.controller;

import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.srv.entity.*;
import com.goodyear.xiot.system.srv.service.*;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.department.entity.XiotSystemDepartment;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.base.utils.NumberUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.XiotSystemTenantVo;
import com.goodyear.xiot.system.constant.XiotSystemConstant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * <p>
 * 租户表 前端控制器
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Transactional
@RestController
@RequestMapping("/user/tenant")
public class XiotSystemTenantController extends SystemBaseController {

    @Autowired // NOSONAR
    XiotSystemTenantService tenantService;
    @Autowired // NOSONAR
    XiotSystemUserService userService;
    @Autowired // NOSONAR
    XiotSystemRoleService roleService;
    @Autowired // NOSONAR
    XiotSystemUserRoleService userRoleService;
    @Autowired // NOSONAR
    XiotSystemMenuService menuService;
    @Autowired // NOSONAR
    XiotSystemDepartmentService departmentService;

    @RequestMapping(value="/add",method= RequestMethod.POST)
    @Log("添加租户")
    public R<XiotSystemTenantVo> add(@Validated @RequestBody XiotSystemTenantVo tenantVo){

        XiotSystemTenant tenant = new XiotSystemTenant();
        BeanCopyUtil.copyProperties(tenantVo, tenant);

        //设置secret
        tenant.setSecret(NumberUtil.getUUID());

        //todo 目前版本不验证租户的手机号和邮箱唯一，后续如果有需要再迭代

        //保存租户信息
        tenantService.save(tenant);

        //校验租户手机号能否作为租户管理员账号名称使用，以及手机号和邮箱是否已被占用
        userService.userCanAdd(tenant.getTenantMobile(),tenant.getTenantMobile(),tenant.getTenantMail());

        //为当前租户添加默认部门根目录
        XiotSystemDepartment department = new XiotSystemDepartment();
        department.setName(tenant.getTenantName())
                .setLevel(1L)
                .setStatus(1)
                .setIsPosition(1)
                .setParentId(0L)
                .setTenant_id(tenant.getTenantId());
        departmentService.addDepartment(department);

        //生成租户管理员
        XiotSystemUser user = new XiotSystemUser();
        user.setTenantId(tenant.getTenantId())
                .setMail(tenant.getTenantMail())
                .setMobile(tenant.getTenantMobile())
                .setUsername(tenant.getTenantMobile())
                .setPassword(SecureUtil.md5(XiotSystemConstant.DEFAULT_PW))
                .setStatus(true)
                .setDepartmentId(department.getDepartmentId())
                .setIsDefault(true);
        userService.save(user);

        //为当前租户添加默认角色"超级管理员"
        List<XiotSystemMenu> menuList = menuService.getList();
        XiotSystemRole role = new XiotSystemRole();
        role.setName(XiotSystemConstant.TENANT_ROLE)
            .setRemark(XiotSystemConstant.TENANT_ROLE_REMARK)
            .setTenantId(tenant.getTenantId())
                //给超级管理员配置默认的菜单权限
            .setMenuInfos(menuList);
        roleService.addRole(role);

        //添加角色和租户管理员关联关系
        XiotSystemUserRole userRole = new XiotSystemUserRole();
        userRole.setRoleId(role.getRoleId()).setUserId(user.getUserId());
        userRoleService.save(userRole);

        BeanCopyUtil.copyProperties(tenant, tenantVo);
        tenantVo.setUserName(tenantVo.getTenantMobile());
        R<XiotSystemTenantVo> r = new R<>();
        r.setData(tenantVo);
        return r;
    }

    @RequestMapping(value="/update",method= RequestMethod.POST)
    @Log("更新租户")
    public R<XiotSystemTenantVo> update(@Validated @RequestBody XiotSystemTenantVo tenantVo){

        XiotSystemTenant tenant = new XiotSystemTenant();
        BeanCopyUtil.copyProperties(tenantVo, tenant);

        //todo 目前版本不验证租户的手机号和邮箱唯一，后续如果有需要再迭代

        //保存
        tenantService.updateById(tenant);

        BeanCopyUtil.copyProperties(tenant, tenantVo);
        tenantVo.setUserName(tenantVo.getTenantMobile());
        R<XiotSystemTenantVo> r = new R<>();
        r.setData(tenantVo);
        return r;
    }

    @RequestMapping(value="/list",method= RequestMethod.POST)
    @Log("获取租户列表")
    public R<Page<XiotSystemTenantVo>> list(@NotNull @RequestParam(value = "current") Long current,
                                            @NotNull @RequestParam(value = "size") Long size){

        Page<XiotSystemTenant> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);

        Page<XiotSystemTenant> tenantPage = tenantService.page(page);

        Page<XiotSystemTenantVo> tenantVoPage = new Page<>();
        List<XiotSystemTenantVo> tenantVoList = BeanCopyUtil.copyListProperties(tenantPage.getRecords(), XiotSystemTenantVo::new);

        for(XiotSystemTenantVo vo: tenantVoList){
            //获取该租户下的默认管理员
            XiotSystemUser user = userService.getDefaultUserByTenantId(vo.getTenantId());
            if(null != user){
                vo.setUserName(user.getUsername());
                vo.setUserId(user.getUserId());
            }
        }

        tenantVoPage.setRecords(tenantVoList)
                .setCurrent(page.getCurrent())
                .setPages(page.getPages())
                .setSize(page.getSize())
                .setTotal(page.getTotal());

        R<Page<XiotSystemTenantVo>> r = new R<>();
        r.setData(tenantVoPage);
        return r;
    }

    @RequestMapping(value="/delete",method= RequestMethod.POST)
    @Log("删除租户")
    public R delete(@RequestParam("tenantIdList")List<Long> tenantIdList){

        if(tenantIdList.contains(1L)){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_TENANT_DISABLE_DELETE);
        }

        tenantService.removeByIds(tenantIdList);

        R r = new R<>();
        r.setCode(R.SUCCESS);
        return r;
    }
}
