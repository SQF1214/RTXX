package com.goodyear.xiot.system.srv.mapper.system;

import com.baomidou.mybatisplus.annotation.SqlParser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.system.api.model.vo.XiotSystemMenuVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemMenu;
import com.goodyear.xiot.system.srv.entity.XiotSystemRole;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 菜单管理 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
public interface UserActiveMapper extends BaseMapper<XiotSystemMenu> {

    /**
     * 活跃用户数
     * @param startTime
     * @param endTime
     * @param roleType
     * @return
     */
    @Select({"<script>",
            "select count(user_id) from  " ,
            "( " ,
            "select sg.user_id from xiot_system_log sg " ,
            "join xiot_system_user_role sur on sg.user_id = sur.user_id " ,
            "join xiot_system_role role on role.role_id = sur.role_id " ,
            "where sg.operation='用户登录' " ,
            "<if test='startTime != null '>",
            "    AND sg.create_time &gt;= #{startTime}",
            "</if>",
            "<if test='endTime != null '>",
            "    AND sg.create_time &lt; #{endTime}",
            "</if>",
            "<if test='roleType != null and roleType != \"\"'> ",
            "    and role.name LIKE CONCAT('%', #{roleType}, '%')",
            " </if>",
            "group by sg.user_id " ,
            ") t",
            "</script>"})
    @SqlParser(filter = true)
    int getAvticceUser(@Param("startTime") LocalDate startTime,@Param("endTime") LocalDate endTime, @Param("roleType")  String roleType);


    /**
     * 登录次数
     */
    @Select({"<script>",
            "select count(DISTINCT sg.id) from xiot_system_log sg " ,
            "join xiot_system_user_role sur on sg.user_id = sur.user_id " ,
            "join xiot_system_role role on role.role_id = sur.role_id " ,
            "where sg.operation='用户登录' " ,
            "<if test='startTime != null '>",
            "    AND sg.create_time &gt;= #{startTime}",
            "</if>",
            "<if test='endTime != null '>",
            "    AND sg.create_time &lt; #{endTime}",
            "</if>",
            "<if test='roleType != null and roleType != \"\" '> ",
            "    and role.name LIKE CONCAT('%', #{roleType}, '%')",
            " </if>",
            "</script>"})
    @SqlParser(filter = true)
    int loginCount(@Param("startTime") LocalDate startTime,@Param("endTime") LocalDate endTime, @Param("roleType")  String roleType);
    /**
     * 登出次数
     */
    @Select({"<script>",
            "select count(DISTINCT sg.id) from xiot_system_log sg " ,
            "join xiot_system_user_role sur on sg.user_id = sur.user_id " ,
            "join xiot_system_role role on role.role_id = sur.role_id " ,
            "where sg.operation='用户登出' " ,
            "<if test='startTime != null '>",
            "    AND sg.create_time &gt;= #{startTime}",
            "</if>",
            "<if test='endTime != null '>",
            "    AND sg.create_time &lt; #{endTime}",
            "</if>",
            "<if test='roleType != null and roleType != \"\" '> ",
            "    and role.name LIKE CONCAT('%', #{roleType}, '%')",
            " </if>",
            "</script>"})
    @SqlParser(filter = true)
    int loginOutCount(@Param("startTime") LocalDate startTime,@Param("endTime") LocalDate endTime, @Param("roleType")  String roleType);
    /**
     * 活跃用户top10
     */
    @Select({"<script>",
            " select sg.user_id userId,sg.username userName,total ",
            " from ( ",
            " 	select user_id,username,operation,count(*) total  ",
            " 	from xiot_system_log  ",
            " 	where 1=1",
            "<if test='startTime != null '>",
            "    AND create_time &gt;= #{startTime}",
            "</if>",
            "<if test='endTime != null '>",
            "    AND create_time &lt; #{endTime}",
            "</if>",
            " 	group by user_id,username,operation ",
            " ) sg ",
            " join xiot_system_user_role sur on sg.user_id = sur.user_id ",
            " join xiot_system_role role on role.role_id = sur.role_id ",
            " where sg.operation='用户登录' ",
            "<if test='roleType != null and roleType != \"\" '> ",
            "    and role.name LIKE CONCAT('%', #{roleType}, '%')",
            " </if>",
            " group by sg.user_id,sg.username ",
            " order by total desc ",
            " limit 10 ",
            "</script>"})
    @SqlParser(filter = true)
    List<Map<String,Object>> getAvtiveUserTop(@Param("startTime") LocalDate startTime, @Param("endTime") LocalDate endTime, @Param("roleType")  String roleType);
    /**
     * 根据用户id查询角色名称
     */
    @Select("<script>" +
            "select sur.user_id userId,GROUP_CONCAT(role.name) AS roles \n" +
            "from xiot_system_role role\n" +
            "join xiot_system_user_role sur on role.role_id = sur.role_id\n" +
            "where sur.user_id in \n" +
            " <foreach collection='userIdList' item='id' open='(' separator=',' close=')'>" +
            " #{id}" +
            " </foreach>" +
            "group by sur.user_id " +
            " </script>")
    @SqlParser(filter = true)
    List<Map<String,String>> getRoleListByUserIdList(@Param("userIdList") List<String> userIdList);
    /**
     * 用户登录分布
     */
    @Select("<script>" +
            "select name roleName,count(*) total from (\n" +
            "select *,row_number() over(PARTITION by id order by roleType) rownumber from (\n" +
            "select sg.id,sg.user_id,sg.username,role.name, \n" +
            "case when role.name='rtemplant' then 1\n" +
            "when role.name='rtemmu' then 2\n" +
            "when role.name='rtemhpt' then 3\n" +
            "when role.name='rtemrt_consultant' then 4\n" +
            "when role.name='rtemsho' then 5 else 0 end roleType\n" +
            "from xiot_system_log sg\n" +
            "join xiot_system_user_role sur on sg.user_id = sur.user_id\n" +
            "join xiot_system_role role on role.role_id = sur.role_id\n" +
            "where sg.operation=\"用户登录\"\n" +
            "and sg.create_time&gt;='2025-07-29'\n" +
            "and sg.create_time&lt;='2025-11-29'\n" +
            "and role.name like 'rtem%' \n" +
            ") t  where roleType>0\n" +
            ") number where rownumber='1'\n" +
            "group by name" +
            " </script>")
    @SqlParser(filter = true)
    List<Map<String,String>> loginCountByRtem(@Param("userIdList") List<String> userIdList);


    @Select({"<script>",
            "select name roleName,count(*) total from (\n" +
                    "select *,row_number() over(PARTITION by id order by roleType) rownumber from (\n" +
                    "select sg.id,sg.user_id,sg.username,role.name, \n" +
                    "case when role.name like 'rtmcplant' then 1\n" +
                    "when role.name like 'rtmcmu' then 2\n" +
                    "when role.name like 'rtmchpt' then 3\n" +
                    "when role.name like 'rtmcrt_consultant' then 4\n" +
                    "when role.name like 'rtmcsho' then 5 else 0 end roleType\n" +
                    "from xiot_system_log sg\n" +
                    "join xiot_system_user_role sur on sg.user_id = sur.user_id\n" +
                    "join xiot_system_role role on role.role_id = sur.role_id\n" +
                    "where sg.operation=\"用户登录\"  \n" +
                    "<if test='startTime != null '>",
            "    AND sg.create_time &gt;= #{startTime}",
            "</if>",
            "<if test='endTime != null '>",
            "    AND sg.create_time &lt; #{endTime}",
            "</if>",
            ") t  where roleType>0\n" +
                    ") number where rownumber='1'\n" +
                    "group by name" +
                    " </script>"})
    @SqlParser(filter = true)
    List<Map<String,String>> loginCountByRtmcRole(@Param("startTime") LocalDate startTime, @Param("endTime") LocalDate endTime);
    @Select({"<script>",
            "select name roleName,count(*) total from (\n" +
                    "select *,row_number() over(PARTITION by id order by roleType) rownumber from (\n" +
                    "select sg.id,sg.user_id,sg.username,role.name, \n" +
                    "case when role.name like 'rtemplant' then 1\n" +
                    "when role.name like 'rtemmu' then 2\n" +
                    "when role.name like 'rtemhpt' then 3\n" +
                    "when role.name like 'rtemrt_consultant' then 4\n" +
                    "when role.name like 'rtemsho' then 5 else 0 end roleType\n" +
                    "from xiot_system_log sg\n" +
                    "join xiot_system_user_role sur on sg.user_id = sur.user_id\n" +
                    "join xiot_system_role role on role.role_id = sur.role_id\n" +
                    "where sg.operation=\"用户登录\"\n" +
                    "<if test='startTime != null '>",
            "    AND sg.create_time &gt;= #{startTime}",
            "</if>",
            "<if test='endTime != null '>",
            "    AND sg.create_time &lt; #{endTime}",
            "</if>",
            ") t  where roleType>0\n" +
                    ") number where rownumber='1'\n" +
                    "group by name" +
                    " </script>"})
    @SqlParser(filter = true)
    List<Map<String,String>> loginCountByRtemRole(@Param("startTime") LocalDate startTime, @Param("endTime") LocalDate endTime);

    /**
     * 一次性获取近30天内rtmc和rtem的登录分布数据
     * @param startDate 开始日期
     * @return 每日登录统计列表
     */
    @Select({"<script>",
            "select loginDate, roleType, count(*) as total ",
            "from (",
            "  select DISTINCT DATE_FORMAT(sg.create_time, '%Y-%m-%d') as loginDate, ",
            "         sg.user_id, ",
            "         case when role.name like 'rtmc%' then 'rtmc' ",
            "              when role.name like 'rtem%' then 'rtem' ",
            "         end as roleType ,sg.create_time ",
            "  from xiot_system_log sg ",
            "  join xiot_system_user_role sur on sg.user_id = sur.user_id ",
            "  join xiot_system_role role on role.role_id = sur.role_id ",
            "  where sg.operation='用户登录' ",
            "    and sg.create_time &gt;= #{startDate} ",
            "    and sg.create_time &lt; #{endDate} ",
            "    and (role.name like 'rtmc%' or role.name like 'rtem%') ",
            ") t ",
            "group by loginDate, roleType ",
            "order by loginDate asc, roleType asc",
            "</script>"})
    @SqlParser(filter = true)
    List<Map<String, Object>> loginCountLast30Days(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
    @Select({"<script>",
            " select sg.user_id userId,sg.username userName,total ",
            " from ( ",
            " 	select user_id,username,operation,count(*) total  ",
            " 	from xiot_system_log  ",
            " 	where 1=1",
            "<if test='startTime != null '>",
            "    AND create_time &gt;= #{startTime}",
            "</if>",
            "<if test='endTime != null '>",
            "    AND create_time &lt; #{endTime}",
            "</if>",
            " 	group by user_id,username,operation ",
            " ) sg ",
            " join xiot_system_user_role sur on sg.user_id = sur.user_id ",
            " join xiot_system_role role on role.role_id = sur.role_id ",
            " where sg.operation='用户登录' ",
            "<if test='roleType != null and roleType != \"\" '> ",
            "    and role.name LIKE CONCAT('%', #{roleType}, '%')",
            " </if>",
            " group by sg.user_id,sg.username ",
            " order by total desc ",
            "</script>"})
    @SqlParser(filter = true)
    List<Map<String,Object>> getAvtiveUserTopNo10(@Param("startTime") LocalDate startTime, @Param("endTime") LocalDate endTime, @Param("roleType")  String roleType);


    @Select({"<script>",
            "select count(DISTINCT user.user_id) from xiot_system_user user " ,
            "join xiot_system_user_role sur on user.user_id = sur.user_id " ,
            "join xiot_system_role role on role.role_id = sur.role_id " ,
            "where user.is_delete='0' and user.status='1' and user.tenant_id!=1 ",
            "<if test='roleType != null and roleType != \"\" '> ",
            "    and role.name LIKE CONCAT('%', #{roleType}, '%')",
            " </if>",
            "</script>"})
    @SqlParser(filter = true)
    int getTotalUserCount(@Param("roleType") String roleType);
}
