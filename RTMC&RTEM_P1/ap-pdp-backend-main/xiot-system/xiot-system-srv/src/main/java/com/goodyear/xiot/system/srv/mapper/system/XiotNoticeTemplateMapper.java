package com.goodyear.xiot.system.srv.mapper.system;

import com.baomidou.mybatisplus.annotation.SqlParser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeTemplate;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * 通知模板信息 Mapper 接口
 * </p>
 *
 * @author wanglin
 * @since 2021-02-26
 */
public interface XiotNoticeTemplateMapper extends BaseMapper<XiotNoticeTemplate> {
    @SqlParser(filter = true)
    @Select("<script>" +
            " select *" +
            " from xiot_notice_template" +
            " where id = #{id}" +
            " </script>")
    XiotNoticeTemplate getByIdFromAll(@Param("id") Long id);
}
