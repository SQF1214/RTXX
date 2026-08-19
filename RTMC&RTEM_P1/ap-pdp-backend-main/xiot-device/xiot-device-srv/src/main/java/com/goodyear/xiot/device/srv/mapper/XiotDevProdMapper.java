package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.annotation.SqlParser;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdDto;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.web.share.vo.ProdVo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 产品表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
public interface XiotDevProdMapper extends BaseMapper<XiotDevProd> {


    /**
     * 获取有设备的产品
     *
     * @return
     */
    List<XiotDevProdDto> getHaveDeviceProd(@Param(Constants.WRAPPER) Wrapper<XiotDevDevice> qw, @Param("prodTypeId") Long prodTypeId);

    /**
     * 有获取平台级别的标准产品，需过滤掉租户验证
     *
     * @param page
     * @param qw
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<XiotDevProdDto> getPage(Page<XiotDevProdDto> page, @Param(Constants.WRAPPER) Wrapper<XiotDevProd> qw);

    /**
     * 获取标准产品不需要租户字段过滤
     *
     * @param qw
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    XiotDevProdDto getStandardProdById(@Param(Constants.WRAPPER) Wrapper<XiotDevProd> qw);

    XiotDevProdDto findById(Long id);


    XiotDevProdDto findByNo(String prodNo);
    /**
     * 根据权限类型获取有设备的产品
     *
     * @param userType
     * @param userId
     * @param prodTypeId
     * @return
     */
    List<XiotDevProdDto> getHaveDeviceProdByPerm(@Param("userType") String userType, @Param("userId") Long userId, @Param("prodTypeId") Long prodTypeId);

    /**
     * 获取指定设备集合所在的产品
     *
     * @param devIds
     * @param prodTypeId
     * @return
     */
    List<XiotDevProdDto> getProdByDevId(@Param("devIds") List<Long> devIds, @Param("prodTypeId") Long prodTypeId);

    @Select("select prod_no,prod_name,prod_type_name from xiot_device.xiot_dev_prod prod " +
            "left join xiot_dev_prod_type prod_type on prod.prod_type_id = prod_type.prod_type_id")
    List<ProdVo> getProdVoList();
}
