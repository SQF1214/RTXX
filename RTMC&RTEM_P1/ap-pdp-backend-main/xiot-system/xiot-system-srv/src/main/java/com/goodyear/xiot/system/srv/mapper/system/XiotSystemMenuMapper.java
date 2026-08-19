package com.goodyear.xiot.system.srv.mapper.system;

import com.baomidou.mybatisplus.annotation.SqlParser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.system.api.model.vo.XiotSystemMenuVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemMenu;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 菜单管理 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
public interface XiotSystemMenuMapper extends BaseMapper<XiotSystemMenu> {

    Set<String> getPermsByUserId(@Param("userId") long userId);

    @SqlParser(filter = true)
    @Select("truncate xiot_system_menu")
    void clean();

    @SqlParser(filter = true)
    List<String> getButtonPermsByRoleId(@Param("roleIds") Collection<Long> roleIds);

    List<XiotSystemMenuVo> getMenusByRoleId(Long roleId);
}
