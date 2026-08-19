package com.goodyear.xiot.system.srv.web.frontend.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.srv.entity.XiotSystemMenu;
import com.goodyear.xiot.system.srv.entity.XiotSystemRole;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemMenuMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemRoleService;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.vo.XiotSystemMenuVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemRoleVo;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.srv.entity.XiotSystemMenu;
import com.goodyear.xiot.system.srv.entity.XiotSystemRole;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemMenuMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemRoleService;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * <p>
 * 角色表 前端控制器
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Transactional
@RestController
@RequestMapping("/user/role")
public class XiotSystemRoleController extends SystemBaseController {

    @Autowired // NOSONAR
    private XiotSystemRoleService roleService;
    @Resource
    private XiotSystemMenuMapper systemMenuMapper;

    @RequestMapping(value="/list",method=RequestMethod.POST)
    public R<Page<XiotSystemRoleVo>> listAdminRoles(@RequestParam(value = "current", defaultValue = "0")Long current,
                                                    @RequestParam(value = "size", defaultValue = "-1")Long size,
                                                    @RequestParam(value = "keyword",required = false)String keyword){

        Page<XiotSystemRole> page= new Page<>();
        page.setCurrent(current);
        page.setSize(size);
        Page<XiotSystemRoleVo> voList=roleService.getVOList(page,keyword);

        R<Page<XiotSystemRoleVo>> result = new R<>();
        result.setData(voList);
        result.setCode(R.SUCCESS);
        return result;
    }

    @RequestMapping(value="/add",method= RequestMethod.POST)
    @OperatorLog(operation ="添加角色")
    public R addAdminRole(@Validated @RequestBody XiotSystemRoleVo roleVo){

        XiotSystemRole role = new XiotSystemRole();
        BeanCopyUtil.copyProperties(roleVo, role);

        List<XiotSystemMenu> menuList = BeanCopyUtil.copyListProperties(roleVo.getMenuInfos(), XiotSystemMenu::new);
        role.setMenuInfos(menuList);

        roleService.addRole(role);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    @RequestMapping(value="/update",method=RequestMethod.POST)
    @OperatorLog(operation ="更新角色")
    public R<XiotSystemRoleVo> updateAdminRole(@Validated @RequestBody XiotSystemRoleVo roleVo){

        XiotSystemRole role = new XiotSystemRole();
        BeanCopyUtil.copyProperties(roleVo, role);
        List<XiotSystemMenu> menuList = BeanCopyUtil.copyListProperties(roleVo.getMenuInfos(), XiotSystemMenu::new);
        role.setMenuInfos(menuList);

        roleService.updateRole(role);

        BeanCopyUtil.copyProperties(role, roleVo);
        List<XiotSystemMenuVo> menuVoList = BeanCopyUtil.copyListProperties(role.getMenuInfos(), XiotSystemMenuVo::new);
        roleVo.setMenuInfos(menuVoList);

        R<XiotSystemRoleVo> r = new R<>();
        r.setData(roleVo);
        r.setCode(R.SUCCESS);
        return r;
    }

    @RequestMapping(value="/delete",method=RequestMethod.GET)
    @OperatorLog(operation ="删除角色")
    public R deleteAdminRole(@RequestParam("id") Long roleId){

        roleService.delete(roleId);

        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    @RequestMapping(value="/menuinfos",method=RequestMethod.POST)
    public  R<List<XiotSystemMenuVo>> getMenuIdsByRoleId(@RequestParam("id")Long roleId){
        if (roleId==null || roleId<0){
            throwParamException();
        }
        R<List<XiotSystemMenuVo>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(systemMenuMapper.getMenusByRoleId(roleId));
        return r;
    }
}
