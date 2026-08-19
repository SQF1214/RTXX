package com.goodyear.xiot.alarm.srv.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.srv.entity.AlarmAudioFile;
import com.goodyear.xiot.alarm.srv.entity.AlarmGuidanceFile;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * <p>
 * 报警音源配置表 Mapper 接口
 * </p>
 *
 */
public interface AlarmAudioFileMapper extends BaseMapper<AlarmAudioFile> {

    /**
     * 根据名字模糊分页查询
     */
    @Select({
        "<script>",
        "select * from alarm_audio_file",
        "<where> 1 = 1 ",
        "  <if test='search != null and search != \"\"'>",
        "    and file_name LIKE CONCAT('%', #{search}, '%')",
        "    or user_name LIKE CONCAT('%', #{search}, '%')",
        "    or audio_name LIKE CONCAT('%', #{search}, '%')",
        "  </if>",
        "</where>",
        "</script>"
    })
    Page<AlarmAudioFile> pageByData(Page<AlarmAudioFile> page, @Param("search")  String search);
    /**
     * 设置当前用户的所有音源为未启用
     */
    @Update("update alarm_audio_file set is_enable='2'")
    void setDisableByUser();
    /**
     * 根据userid获取当前启用的音源文件
     */
    @Select({
            "<script>",
            "select * from alarm_audio_file where is_enable='1' limit 1",
            "</script>"
    })
    AlarmAudioFile getEnableAudioByUserId();
}
