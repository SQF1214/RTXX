package com.goodyear.xiot.system.srv.mapper.system;


import com.baomidou.mybatisplus.annotation.SqlParser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.OperationPanelLog;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.XiotSystemLog;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 操作功能区日志表  Mapper 接口
 * </p>
 *
 */
public interface OperationPanelLogMapper extends BaseMapper<OperationPanelLog> {

    /**
     * 查询模块访问频次统计（Top 10）
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 包含Top 10数据的列表
     */
    @Select({"<script>",
            " SELECT sg.panel, COUNT(sg.panel) AS total ",
            " FROM ( ",
            "     SELECT opl.panel, opl.user_id ",
            "     FROM operation_panel_log opl ",
            "     WHERE 1=1",
            "     <if test='startTime != null'>",
            "         AND opl.create_time &gt;= #{startTime}",
            "     </if>",
            "     <if test='endTime != null'>",
            "         AND opl.create_time &lt; #{endTime}",
            "     </if>",
            " ) sg ",
            " JOIN xiot_system_user u ON sg.user_id = u.user_id ",
            " JOIN xiot_system_user_role sur ON sg.user_id = sur.user_id ",
            " JOIN xiot_system_role role ON role.role_id = sur.role_id ",
            " WHERE 1=1 ",
            " <if test='roleType != null and roleType != \"\"'>",
            "     AND role.name LIKE CONCAT('%', #{roleType}, '%')",
            " </if>",
            " GROUP BY sg.panel",  // 增加按用户名分组
            " ORDER BY total DESC ",
            " LIMIT 10",
            "</script>"})
    @SqlParser(filter = true)
    List<Map<String, Object>> countByPanel(@Param("startTime") LocalDate startTime, @Param("endTime") LocalDate endTime, @Param("roleType") String roleType);

    /**
     * 根据用户和模块统计日志，用于导出
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param roleType 角色类型（rtmc或rtem）
     * @return 包含用户、模块和总数的列表
     */
    @Select({"<script>",
            " SELECT sg.panel, sg.user_name, COUNT(sg.panel) AS total ",
            " FROM ( ",
            "     SELECT opl.panel, opl.user_id, u.username as user_name ",
            "     FROM operation_panel_log opl ",
            "     JOIN xiot_system_user u ON opl.user_id = u.user_id ",
            "     WHERE 1=1",
            "     <if test='startTime != null'>",
            "         AND opl.create_time &gt;= #{startTime}",
            "     </if>",
            "     <if test='endTime != null'>",
            "         AND opl.create_time &lt; #{endTime}",
            "     </if>",
            " ) sg ",
            " JOIN xiot_system_user_role sur ON sg.user_id = sur.user_id ",
            " JOIN xiot_system_role role ON role.role_id = sur.role_id ",
            " WHERE 1=1 ",
            " <if test='roleType != null and roleType != \"\"'>",
            "     AND role.name LIKE CONCAT('%', #{roleType}, '%')",
            " </if>",
            " GROUP BY sg.panel, sg.user_name ",
            " ORDER BY total DESC ",
            "</script>"})
    @SqlParser(filter = true)
    List<Map<String, Object>> countByPanelAndUser(@Param("startTime") LocalDate startTime, @Param("endTime") LocalDate endTime, @Param("roleType") String roleType);

}
