package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdTypeDto;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.entity.XiotDevProdType;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * <p>
 * 产品类型表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
public interface XiotDevProdTypeMapper extends BaseMapper<XiotDevProdType> {

    /**
     * 获取下面有设备的产品类型
     *
     * @param qw
     * @return
     */
    List<XiotDevProdTypeDto> getHaveDeviceProdType(@Param(Constants.WRAPPER) Wrapper<XiotDevDevice> qw);

    /**
     * 获取下面有产品的产品类型
     *
     * @param qw
     * @return
     */
    List<XiotDevProdTypeDto> getHaveProdProdType(@Param(Constants.WRAPPER) Wrapper<XiotDevProd> qw);

    /**
     * 根据权限类型 用户/用户组，获取有设备的产品类型
     *
     * @param userType
     * @return
     */
    List<XiotDevProdTypeDto> getHaveDeviceProdTypeByPerm(@Param("userType") String userType, @Param("userId") Long userId);

    /**
     * 获取指定设备集合所在的产品类型
     * @param devIds
     * @return
     */
    List<XiotDevProdTypeDto> getProdTypeByDevIds(@Param("devIds") Collection<Long> devIds);

}
