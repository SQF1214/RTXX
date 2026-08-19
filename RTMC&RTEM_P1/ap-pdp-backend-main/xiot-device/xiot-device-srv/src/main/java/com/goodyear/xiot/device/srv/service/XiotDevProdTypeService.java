package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdTypeVo;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.entity.XiotDevProdType;

import java.util.Collection;
import java.util.List;

/**
 * <p>
 * 产品类型表 服务类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
public interface XiotDevProdTypeService extends IService<XiotDevProdType> {
    /**
     * 从设备获取已有的产品品类
     *
     * @param qw
     * @return
     */
    List<XiotDevProdTypeVo> getHaveDeviceProdType(QueryWrapper<XiotDevDevice> qw);

    /**
     * 从产品获取已有的产品品类
     *
     * @param qw
     * @return
     */
    List<XiotDevProdTypeVo> getHaveProdProdType(Wrapper<XiotDevProd> qw);

    /**
     * 根据权限类型 用户/用户组，获取有设备的产品类型
     *
     * @param userType
     * @param userId
     * @return
     */
    List<XiotDevProdTypeVo> getHaveDeviceProdTypeByPerm(String userType, Long userId);

    /**
     * 获取指定设备集合所在的产品类型
     *
     * @param devIds
     * @return
     */
    List<XiotDevProdTypeVo> getProdTypeByDevIds(Collection<Long> devIds);
}
