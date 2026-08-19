package com.goodyear.xiot.alarm.srv.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.alarm.srv.entity.AlarmGuidanceFile;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * 指导文件表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2025-07-22
 */
public interface AlarmGuidanceFileMapper extends BaseMapper<AlarmGuidanceFile> {

    /**
     * 根据文件名模糊查询指导文件及关联的设备信息
     * @param fileName 用于模糊匹配的文件名
     * @return 结果列表
     */
    @Select({
        "<script>",
        "SELECT",
        "  *",
        "FROM alarm_guidance_file ",
        "<where>",
        "  is_deleted != 1 ",
        "  <if test='fileName != null and fileName != \"\"'>",
        "    and file_name LIKE CONCAT('%', #{fileName}, '%')",
        "  </if>",
            "  <if test='type != null and type != \"\"'>",
            "    and type=#{type}",
            "  </if>",
        "</where>",
        "</script>"
    })
    Page<AlarmGuidanceFile> pageByData(Page<AlarmGuidanceFile> page, @Param("fileName")  String fileName,@Param("type")  String type);
}
