package com.goodyear.xiot.alarm.srv.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.AlarmLogVo;
import com.goodyear.xiot.alarm.api.model.vo.XiotAlarmRtemCountVo;
import com.goodyear.xiot.alarm.srv.entity.AlarmLog;
import com.goodyear.xiot.alarm.srv.entity.AnalyzeCardConf;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 分析卡片配置表表 Mapper 接口
 * </p>
 */
public interface AnalyzeCardConfMapper extends BaseMapper<AnalyzeCardConf> {


    /**
     * 根据编号获取信息（用于新增时判断重复数据）
     * @return
     */
    @Select({
            "<script>",
            "select count(1) from analyze_card_conf where favorite_no=#{favoriteNo} ",
            "</script>"
    })
    int getByNo(@Param("favoriteNo") String favoriteNo);
    /**
     * 根据编号获取信息（用于修改时判断重复数据）
     * @return
     */
    @Select({
            "<script>",
            "select count(1) from analyze_card_conf where favorite_no=#{vo.favoriteNo} and id!=#{vo.id}",
            "</script>"
    })
    int getOtherByNo(@Param("vo") AnalyzeCardConf analyzeCardConf);


    /**
     * 根据名字模糊分页查询
     */
    @Select({
            "<script>",
            "select * from analyze_card_conf ",
            "<where> 1 = 1 ",
            "  <if test='vo.favoriteNo != null and vo.favoriteNo != \"\"'>",
            "    and favorite_no = #{vo.favoriteNo} ",
            "  </if>",
            "  <if test='vo.module != null and vo.module != \"\"'>",
            "    and module = #{vo.module} ",
            "  </if>",
            "  <if test='vo.search != null and vo.search != \"\"'>",
            "    and (name LIKE CONCAT('%', #{vo.search}, '%')",
            "    or content LIKE CONCAT('%', #{vo.search}, '%'))",
            "  </if>",
            "</where>",
            "</script>"
    })
    Page<AnalyzeCardConf> pageByData(Page<AnalyzeCardConf> page, @Param("vo")   AnalyzeCardConf analyzeCardConf);
}
