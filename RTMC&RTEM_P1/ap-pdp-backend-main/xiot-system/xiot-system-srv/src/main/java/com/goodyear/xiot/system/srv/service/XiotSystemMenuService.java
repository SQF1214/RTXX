package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.api.model.vo.XiotSystemMenuVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemMenu;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * 菜单管理 服务类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
public interface XiotSystemMenuService extends IService<XiotSystemMenu> {

    /**
     * 获取系统菜单列表，过滤出required=1和 非租户管理菜单:用于创建租户管理员角色的菜单添加
     * @return
     */
    List<XiotSystemMenu> getList();

    List<XiotSystemMenuVo> getListByParentId(Long parentId);

    Set<String> getPermsByUserId(Long  userId);

    int updateMenu(XiotSystemMenu menu);

    List<XiotSystemMenuVo> getThreeLevelMenuListV2(List<Long> menuIds);

    XiotSystemMenuVo addMenu(XiotSystemMenu menu);
}
