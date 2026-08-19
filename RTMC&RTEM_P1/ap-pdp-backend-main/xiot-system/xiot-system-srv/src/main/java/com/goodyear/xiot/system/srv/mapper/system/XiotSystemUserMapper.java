package com.goodyear.xiot.system.srv.mapper.system;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.annotation.SqlParser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.system.srv.entity.XiotSystemUser;
import com.goodyear.xiot.system.srv.web.frontend.department.entity.XiotSystemDepartment;

import java.time.LocalDateTime;
import java.util.Map;
import org.apache.ibatis.annotations.*;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * <p>
 * 用户信息表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Repository
public interface XiotSystemUserMapper extends BaseMapper<XiotSystemUser> {

    @SqlParser(filter = true)
    @Select("<script>" +
            " select *" +
            " from xiot_system_user" +
            " where is_delete = 0" +
            " </script>")
    List<XiotSystemUser> getAll();

    @SqlParser(filter = true)
    @Select("<script>" +
            " select *" +
            " from xiot_system_user" +
            " where is_delete = 0 and username = #{username}" +
            " </script>")
    XiotSystemUser getByUserNameFromAll(@Param("username")String username);

    @SqlParser(filter = true)
    @Select("<script>" +
            " select *" +
            " from xiot_system_user" +
            " where is_delete = 0 and is_default = 1 and tenant_id = #{tenantId}" +
            " </script>")
    XiotSystemUser getDefaultUserByTenantId(@Param("tenantId")Long tenantId);

    @SqlParser(filter = true)
    @Update(" UPDATE xiot_system_user SET password = #{password} WHERE user_id = #{userId}")
    void changePassword(@Param("userId")Long userId, @Param("password")String password);

    @SqlParser(filter = true)
    @Update(
            " UPDATE xiot_system_user " +
            " SET login_status = 1, login_time = #{loginTime}" +
            " WHERE user_id = #{userId}"
    )
    void updateLoginInfoById(@Param("userId") Long userId,
                                       @Param("loginTime") LocalDateTime loginTime);

    @Select({
        "<script>",
        "SELECT user_id id, username FROM xiot_system_user",
        "WHERE user_id IN",
        "<foreach collection='userIds' item='id' open='(' separator=',' close=')'>",
        "#{id}",
        "</foreach>",
        "</script>"
    })
    @InterceptorIgnore(tenantLine = "true")
    List<Map<String, Object>> selectUserIdUsernameMap(@Param("userIds") List<Long> userIds);
    @SqlParser(filter = true)
    @Select("<script>" +
            "select DISTINCT u.mail from xiot_system_role role\n" +
            "join xiot_system_user_role r on role.role_id = r.role_id\n" +
            "join xiot_system_user u on r.user_id = u.user_id\n" +
            "where u.is_delete='0' and u.`status`='1' and receive_notifications=1 and u.mail is not null and u.mail != ''\n" +
            "and role.`name` in " +
            "<foreach collection='roleNames' item='roleName' open='(' separator=',' close=')'>"+
            "#{roleName}"+
            "</foreach>"+
            " </script>")
    List<String> getMailByRoleNames(@Param("roleNames") List<String> roleNames);

    @SqlParser(filter = true)
    @Select("<script>" +
            "select DISTINCT u.mail from xiot_system_role role\n" +
            "join xiot_system_user_role r on role.role_id = r.role_id\n" +
            "join xiot_system_user u on r.user_id = u.user_id\n" +
            "where u.is_delete='0' and u.`status`='1' and receive_notifications=1 and u.mail is not null and u.mail != '' and login_status='1' and now() &lt; login_time + INTERVAL 1 DAY " +
            "and role.`name` in " +
            "<foreach collection='roleNames' item='roleName' open='(' separator=',' close=')'>"+
            "#{roleName}"+
            "</foreach>"+
            " </script>")
    List<String> getMailByRoleNameAndLogin(@Param("roleNames") List<String> roleNames);


    @SqlParser(filter = true)
    @Select("<script>" +
            "select * from xiot_system_user " +
            "where is_delete='0' and receive_notifications=1 and user_id in " +
            "<foreach collection='userIdList' item='userId' open='(' separator=',' close=')'>"+
            "#{userId}"+
            "</foreach>"+
            " </script>")
    List<XiotSystemUser> getListByUserIdList(@Param("userIdList") List<Long> userIdList);
}
