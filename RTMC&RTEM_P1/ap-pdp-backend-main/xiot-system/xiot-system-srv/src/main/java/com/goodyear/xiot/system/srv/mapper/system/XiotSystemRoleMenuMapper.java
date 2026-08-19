package com.goodyear.xiot.system.srv.mapper.system;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.system.api.model.vo.XiotSystemMenuVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemRoleMenu;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 角色菜单表 用来存放角色和菜单之间的关系 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
public interface XiotSystemRoleMenuMapper extends BaseMapper<XiotSystemRoleMenu> {

    List<XiotSystemMenuVo> menuListByRoleId(@Param(value = "roleId")Long roleId);
}
