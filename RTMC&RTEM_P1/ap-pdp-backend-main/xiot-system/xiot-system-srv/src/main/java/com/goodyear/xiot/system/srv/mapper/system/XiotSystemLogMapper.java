package com.goodyear.xiot.system.srv.mapper.system;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.api.model.vo.XiotSystemLogVo;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.XiotSystemLog;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;


/**
 * <p>
 * 日志表  Mapper 接口
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
public interface XiotSystemLogMapper extends BaseMapper<XiotSystemLog> {

    @Select("<script>" +
            " select l.*, GROUP_CONCAT( r.NAME SEPARATOR ', ' ) AS roles" +
            " from xiot_system_log l" +
            " LEFT JOIN xiot_system_user_role ur ON l.user_id = ur.user_id" +
            " LEFT JOIN xiot_system_role r ON ur.role_id = r.role_id " +
            " where l.id is not null" +

            " <if test='startTime != null'>" +
            " AND l.create_time &gt;= #{startTime}" +
            " </if>" +

            " <if test='endTime != null'>" +
            " AND l.create_time &lt;= #{endTime}" +
            " </if>" +

            " <if test='source != null'>" +
            " AND l.source = #{source}" +
            " </if>" +

            " <if test='isBusiness != null'>" +
            " AND l.is_business = #{isBusiness}" +
            " </if>" +

            " <if test='businessType != null and businessType.trim() != &quot;&quot;'>" +
            " AND r.name LIKE CONCAT(#{businessType}, '%')"+
            " </if>" +

            " <if test='keyword != null and keyword.trim() != &quot;&quot;'>" +
            "AND (" +
            " l.username LIKE CONCAT('%', #{keyword}, '%') or " +
            " l.operation LIKE CONCAT('%', #{keyword}, '%') " +
            ")" +
            " </if>" +

            " GROUP BY l.id ORDER BY create_time DESC" +
            " </script>")
    Page<XiotSystemLog> getPage(Page<XiotSystemLog> page,
                                @Param("startTime") LocalDateTime startTime,
                                @Param("endTime") LocalDateTime endTime,
                                @Param("source") Integer source,
                                @Param("isBusiness") Boolean isBusiness,
                                @Param("businessType") String businessType,
                                @Param("keyword") String keyword);
}
