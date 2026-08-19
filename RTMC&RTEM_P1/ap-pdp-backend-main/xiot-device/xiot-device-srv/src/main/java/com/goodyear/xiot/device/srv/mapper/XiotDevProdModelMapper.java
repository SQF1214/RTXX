package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.annotation.SqlParser;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdModelDto;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModelVo;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 产品物模型表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-12-10
 */
public interface XiotDevProdModelMapper extends BaseMapper<XiotDevProdModel> {
    /**
     * 获取所有的有效物模型，全局用过滤租户字段验证
     *
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<XiotDevProdModelDto> getPage(@Param(Constants.WRAPPER) Wrapper<XiotDevProdModel> qw);

    @Select("SELECT m.* FROM xiot_dev_device d LEFT JOIN xiot_dev_prod_model m ON d.prod_id = m.prod_id  ${ew.customSqlSegment}")
    IPage<XiotDevProdModel> page(Page<XiotDevProdModel> page1, @Param(Constants.WRAPPER) Wrapper<XiotDevProdModel> qw);

}
