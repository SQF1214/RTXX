package com.goodyear.xiot.system.srv.mapper.system;

import com.baomidou.mybatisplus.annotation.SqlParser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.system.api.model.vo.XiotSystemRoleVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemRole;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 角色表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
public interface XiotSystemRoleMapper extends BaseMapper<XiotSystemRole> {

    @Select("<script>" +
            " select " +
            " r.*" +
            " from xiot_system_role r " +
            " join xiot_system_user_role ur on ur.role_id=r.role_id" +

            " <if test='userIdList != null and userIdList.size()>0'>" +
            " where ur.user_id in" +
            " <foreach collection='userIdList' item='id' open='(' separator=',' close=')'>" +
            " #{id}" +
            " </foreach>" +
            " </if>" +

            " </script>")
    List<XiotSystemRole> getRoleListByUserIdList(@Param("userIdList") List<Long> userIdList);

    @SqlParser(filter = true)
    @Select("<script>" +
            " select " +
            " r.*" +
            " from xiot_system_role r " +
            " join xiot_system_user_role ur on ur.role_id=r.role_id" +
            " where ur.user_id=#{userId}" +
            " </script>")
    List<XiotSystemRole> getRoleListByUserId(@Param("userId") long userId);
}
