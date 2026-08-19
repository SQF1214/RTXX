package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.api.model.vo.XiotSystemMenuVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemRoleVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemRole;

import java.util.List;

/**
 * <p>
 * 角色表 服务类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
public interface XiotSystemRoleService extends IService<XiotSystemRole> {

    void addRole(XiotSystemRole role);

    void updateRole(XiotSystemRole role);

    Page<XiotSystemRoleVo> getVOList(Page<XiotSystemRole> page, String keyword);

    List<XiotSystemRoleVo> getVoListByUserId(Long userId, Boolean needMenu);

    void delete(Long roleId);

    List<XiotSystemMenuVo> getMenuInfosByRoleId(Long roleId);

    List<XiotSystemRoleVo> getLoginRoleListById(Long userId, boolean needMenu);

    List<XiotSystemRole> getRoleListByUserId(Long userId);

    List<XiotSystemRole> getRoleListByUserIdList(List<Long> userIdList);
}
