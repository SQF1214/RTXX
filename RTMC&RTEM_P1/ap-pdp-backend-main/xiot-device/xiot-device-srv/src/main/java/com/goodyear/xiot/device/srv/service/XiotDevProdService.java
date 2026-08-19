package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdDto;
import com.goodyear.xiot.device.api.model.vo.ProdAddVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdVo;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <p>
 * 产品表 服务类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
public interface XiotDevProdService extends IService<XiotDevProd> {

    /**
     * 从标准产品创建
     *
     * @param stdProdId   标准产品id
     * @param xiotDevProd
     * @param storePolicy
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    XiotDevProd addProductWithStdModel(Long stdProdId, ProdAddVo xiotDevProd, String storePolicy);

    /**
     * 添加产品
     *
     * @param xiotDevProd
     */
    XiotDevProd addProduct(ProdAddVo xiotDevProd);


    /**
     * 删除产品
     *
     * @param prodId
     */
    void deleteProduct(Long prodId);

    /**
     * 获取已有设备所在的产品
     *
     * @return
     */
    List<XiotDevProdVo> getHaveDeviceProd(Wrapper<XiotDevDevice> qw, Long prodTypeId);

    /**
     * 分页条件查询所有的自己创建的产品
     *
     * @param page
     * @param xiotDevProdVo
     * @param domain
     * @return
     */
    Page<XiotDevProdVo> pageProd(Page<XiotDevProdDto> page, XiotDevProdVo xiotDevProdVo, UserDomain domain);

    /**
     * 分页查询所有的标准产品
     *
     * @param page
     * @param prodTypeId
     * @param prodName
     * @return
     */
    Page<XiotDevProdVo> pageStandard(Page<XiotDevProdDto> page, Long prodTypeId, String prodName);

    /**
     * 分页条件查询
     *
     * @param page
     * @param qw
     * @return
     */
    Page<XiotDevProdVo> getPage(Page<XiotDevProdDto> page, Wrapper<XiotDevProd> qw);

    /**
     * 通过产品Id 查询标准产品
     *
     * @param id
     * @return
     */
    XiotDevProdVo getStandardProdById(Long id);

    /**
     * 根据权限类型获取有设备的产品产品
     *
     * @param userType
     * @param userId
     * @param prodTypeId
     * @return
     */
    List<XiotDevProdVo> getHaveDeviceProdByPerms(String userType, Long userId, Long prodTypeId);

    /**
     * 根据设备Id列表获取产品
     *
     * @param devIds
     * @param prodTypeId
     * @return
     */
    List<XiotDevProdVo> getProdByDevId(List<Long> devIds, Long prodTypeId);

    /**
     * 通过id查询自己创建的产品
     *
     * @param id
     * @return
     */
    XiotDevProdDto findById(Long id);

    XiotDevProdDto findByNo(String prodNo);
}
