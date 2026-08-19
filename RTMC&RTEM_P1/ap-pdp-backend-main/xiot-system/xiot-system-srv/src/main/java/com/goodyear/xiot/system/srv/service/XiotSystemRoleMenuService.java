package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.api.model.vo.XiotSystemMenuVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemRoleMenu;

import java.util.List;

/**
 * <p>
 * 角色菜单表 用来存放角色和菜单之间的关系 服务类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
public interface XiotSystemRoleMenuService extends IService<XiotSystemRoleMenu> {

    List<XiotSystemMenuVo> getLoginMenuListByRoleId(Long roleId);
}
