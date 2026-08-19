package com.goodyear.xiot.system.srv.mapper.system;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.annotation.SqlParser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.srv.entity.TeamChangeLog;
import com.goodyear.xiot.system.srv.entity.WorkTeamUser;
import com.goodyear.xiot.system.srv.entity.XiotSystemUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 班组人员对应表 Mapper 接口
 * </p>
 *
 */
@Repository
public interface WorkTeamUserMapper extends BaseMapper<WorkTeamUser> {

    /**
     * 删除时查询班组下是否有人
     * @return
     */
    @Select({
            "<script>",
            "select count(1) total from work_team_user where team_id=#{teamId}",
            "</script>"
    })
    int countUserByTeamId(@Param("teamId") Integer teamId);
    /**
     * 新增和切换班组长时
     * 查询班组人员是否重复
     * @return
     */
    @Select({
            "<script>",
            "select count(1) total from work_team_user where team_id=#{vo.teamId} and user_id=#{vo.userId}",
            "</script>"
    })
    int countByTeamAndUser(@Param("vo") WorkTeamUser teamUser);
    /**
     * 修改时查询班组人员是否重复
     * @return
     */
    @Select({
            "<script>",
            "select count(1) total from work_team_user where team_id=#{vo.teamId} and user_id=#{vo.userId} and id!=#{vo.id}",
            "</script>"
    })
    int countOtherByTeamAndUser(@Param("vo") WorkTeamUser teamUser);
    /**
     * 查询是否已存在班组长
     * @return
     */
    @Select({
            "<script>",
            "select count(1) total from work_team_user " ,
                    "where team_id=#{vo.teamId} and is_admin='1' " ,
            "  <if test='vo.id != null '>",
            "    and id!=#{vo.id}",
            "  </if>",
            "</script>"
    })
    int countByAdmin(@Param("vo") WorkTeamUser teamUser);

    /**
     * 取消班组内的班组长
     * @return
     */
    @Update({
            "<script>",
            "update work_team_user set is_admin='0' where team_id=#{vo.teamId}",
            "</script>"
    })
    int cansulTeamAdmin(@Param("vo") WorkTeamUser teamUser);

    /**
     * 设置班组长
     * @return
     */
    @Update({
            "<script>",
            "update work_team_user set is_admin='1' where team_id=#{vo.teamId} and user_id=#{vo.userId}",
            "</script>"
    })
    int setAdminByTeam(@Param("vo") WorkTeamUser teamUser);

    /**
     *分页查询班组人员信息
     * @return
     */
    @Select({
            "<script>",
            "select wtu.user_id,wtu.id,wtu.team_id, wtu.is_admin,\n" ,
                    "wt.team_name teamName,\n" ,
                    "xsu.username userName\n" ,
                    "from work_team_user wtu\n" ,
                    "join work_team wt on wt.id=wtu.team_id\n" ,
                    "join xiot_system_user xsu on wtu.user_id = xsu.user_id" ,
            "<where> 1=1",
            "<if test='vo.teamId != null and vo.teamId != \"\"'>" +
                    "and wtu.team_id = #{vo.teamId}" ,
            "</if>" ,
            "<if test='vo.search != null and vo.search != \"\"'>" +
            "and ( wt.team_name LIKE CONCAT('%', #{vo.search}, '%') or " ,
            " xsu.username LIKE CONCAT('%', #{vo.search}, '%') )" ,
            "</if>" ,
            "</where>",
            "order by wtu.id desc",
            "</script>"
    })
    Page<WorkTeamUser> selectPage(Page<WorkTeamUser> page, @Param("vo") WorkTeamUser teamUser);

    /**
     *分页查询班组人员信息
     * @return
     */
    @Select({
            "<script>",
            "select wtu.user_id,wtu.id,wtu.team_id, wtu.is_admin, " ,
            "wt.team_name teamName, " ,
            "xsu.username userName " ,
            "from work_team_user wtu " ,
            "join work_team wt on wt.id=wtu.team_id " ,
            "join xiot_system_user xsu on wtu.user_id = xsu.user_id " ,
            "and wtu.team_id = #{teamId} ",
            " order by wtu.id desc ",
            "</script>"
    })
    List<WorkTeamUser> listUserByTeamId(@Param("teamId") Long teamId);
}
