package com.goodyear.xiot.system.srv.mapper.system;

import com.baomidou.mybatisplus.annotation.SqlParser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.system.srv.web.frontend.notice.entity.XiotNoticeConfig;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * 通知配置信息 Mapper 接口
 * </p>
 *
 * @author wanglin
 * @since 2021-02-26
 */
public interface XiotNoticeConfigMapper extends BaseMapper<XiotNoticeConfig> {
    @SqlParser(filter = true)
    @Select("<script>" +
            " select *" +
            " from xiot_notice_config" +
            " where id = #{id}" +
            " </script>")
    XiotNoticeConfig getByIdFromAll(@Param("id") Long id);
}
