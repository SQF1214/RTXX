package com.goodyear.xiot.system.srv.mapper.system;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.system.srv.entity.TeamChangeLog;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * 工作班组切换日志表 Mapper 接口
 * </p>
 *
 */
public interface TeamChangeLogMapper extends BaseMapper<TeamChangeLog> {

    /**
     * 获取当前最新的班组信息
     * @return
     */
//    @Select({
//            "<script>",
//            "select * from team_change_log where end_time is null limit 1",
//            "</script>"
//    })
    @Select({
            "<script>",
            "select * from team_change_log order by start_time desc limit 1",
            "</script>"
    })
    TeamChangeLog getLatestLog();
}
