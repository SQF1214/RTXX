package com.goodyear.xiot.system.srv.mapper.system;


import com.baomidou.mybatisplus.annotation.SqlParser;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import com.goodyear.xiot.system.srv.web.frontend.dict.entity.XiotSystemDict;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;


/**
 * <p>
 * 字典表  Mapper 接口
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
public interface XiotSystemDictMapper extends BaseMapper<XiotSystemDict> {

    Page<XiotSystemDictVo> getVOList(Page<XiotSystemDict> page, @Param(Constants.WRAPPER) QueryWrapper<XiotSystemDictVo> queryWrapper);

    List<XiotSystemDictVo> getTypeList(@Param("tenant_id")Long tenantId);

    @SqlParser(filter = true)
    @Select("<script>" +
            "select * from xiot_system_dict where is_delete='0' and type=#{type}" +
            " </script>")
    List<XiotSystemDictVo> getDictByType(@Param("type")String type);
}
