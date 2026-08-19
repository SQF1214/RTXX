package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.srv.service.XiotSystemRoleMenuService;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.XiotSystemMenuVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemRoleMenu;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemRoleMenuMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemMenuService;
import com.goodyear.xiot.system.srv.service.XiotSystemRoleMenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 角色菜单表 用来存放角色和菜单之间的关系 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Service
public class XiotSystemRoleMenuServiceImpl extends ServiceImpl<XiotSystemRoleMenuMapper, XiotSystemRoleMenu> implements XiotSystemRoleMenuService {

    @Autowired // NOSONAR
    private XiotSystemMenuService menuService;

    @Override
    public List<XiotSystemMenuVo> getLoginMenuListByRoleId(Long roleId) {
        long start=System.currentTimeMillis();
        List<XiotSystemRoleMenu> roleMenuList=this.list(new QueryWrapper<XiotSystemRoleMenu>().lambda().eq(XiotSystemRoleMenu::getRoleId,roleId));
        long end=System.currentTimeMillis();
        log.debug("获取角色对应的菜单:"+String.valueOf(end-start));
        List<Long> menuIds=new ArrayList<>();
        for (XiotSystemRoleMenu roleMenu:roleMenuList){
            menuIds.add(roleMenu.getMenuId());
        }
        if (menuIds.size()>0) {
            List<XiotSystemMenuVo> menuVoList = menuService.getThreeLevelMenuListV2(menuIds);
            return menuVoList;
        }else{
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_ROLE_NO_MENU);

        }


    }
}
