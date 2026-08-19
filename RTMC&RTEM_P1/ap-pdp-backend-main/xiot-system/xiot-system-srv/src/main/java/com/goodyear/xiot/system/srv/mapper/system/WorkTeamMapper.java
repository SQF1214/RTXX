package com.goodyear.xiot.system.srv.mapper.system;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.api.model.vo.TeamChangeLogVo;
import com.goodyear.xiot.system.srv.entity.WorkTeam;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;


/**
 * <p>
 * 工作班组管理表 Mapper 接口
 * </p>
 *
 */
public interface WorkTeamMapper extends BaseMapper<WorkTeam> {

    /**
     * 根据班组名称获取信息（用于新增时判断重复数据）
     * @return
     */
    @Select({
            "<script>",
            "select * from work_team where team_name=#{teamName} limit 1",
            "</script>"
    })
    WorkTeam getTeamByName(@Param("teamName") String teamName);
    /**
     * 根据班组获取信息（用于修改时判断重复数据）
     * @return
     */
    @Select({
            "<script>",
            "select * from work_team where team_name=#{vo.teamName} and id!=#{vo.id} limit 1",
            "</script>"
    })
    WorkTeam getOtherTeamByName(@Param("vo") WorkTeam workteam);

    /**
     * 根据名字模糊分页查询
     */
    @Select({
            "<script>",
            "select * from work_team",
            "<where> 1 = 1 ",
            "  <if test='search != null and search != \"\"'>",
            "    and team_name LIKE CONCAT('%', #{search}, '%')",
            "  </if>",
            "</where>",
            "</script>"
    })
    Page<WorkTeam> pageByData(Page<WorkTeam> page, @Param("search")  String search);

    @Select({
            "<script>",
            "select wt.team_name,\n" +
                    "case when tcl.start_time &lt;= #{startTime} and tcl.end_time &gt;=  #{startTime} then #{startTime} else tcl.start_time end start_time,\n" +
                    "case when tcl.end_time &gt;= #{endTime} and tcl.start_time &lt;= #{endTime} then #{endTime} else tcl.end_time end end_time\n" +
                    "from \n" +
                    "(\n" +
                    "select id,team_id,start_time,case when end_time is null then now() else end_time end end_time from team_change_log\n" +
                    ")  tcl\n" +
                    "left join work_team wt on tcl.team_id = wt.id\n" +
                    "where tcl.start_time &lt;= #{endTime} and tcl.end_time &gt;= #{startTime}",
            "</script>"
    })
    List<TeamChangeLogVo> getTeamWorkTime(@Param("startTime") LocalDateTime startTime,@Param("endTime") LocalDateTime endTime);
}
