package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.service.*;
import com.mysql.cj.util.StringUtils;
import com.goodyear.xiot.base.utils.BeanCopiers;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdDto;
import com.goodyear.xiot.device.api.model.vo.ProdAddVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModelVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdVo;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.config.datasource.DataSourceTransactional;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.emq.service.MqttUserService;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import com.goodyear.xiot.device.srv.entity.XiotDevProdType;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevProdMapper;
import com.goodyear.xiot.device.srv.service.*;
import com.goodyear.xiot.device.srv.util.PageUtils;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 产品表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
@Lazy
@Service
public class XiotDevProdServiceImpl extends ServiceImpl<XiotDevProdMapper, XiotDevProd> implements XiotDevProdService {

    @Resource
    private XiotDevProdMapper prodMapper;
    @Resource
    private XiotDevProdModelService prodModelService;
    @Resource
    private XiotDevPermsService permsService;
    @Resource
    private XiotDevDeviceMapper devDeviceMapper;
    @Resource
    private XiotDevTagRelService tagRelService;
    @Resource
    private MqttUserService mqttUserService;
    @Resource
    private XiotDevProdTypeService prodTypeService;


    /**
     * 同租户下的产品编码和名称不允许重复
     *
     * @param prodName 产品名称
     * @param prodNo   产品编码
     */
    private void validateProdNameAndNo(String prodName, String prodNo) {
        LambdaQueryWrapper<XiotDevProd> validateQuery = new LambdaQueryWrapper<>();
        validateQuery
                .eq(XiotDevProd::getProdName, prodName)
                .or()
                .eq(XiotDevProd::getProdNo, prodNo);
        Integer num = prodMapper.selectCount(validateQuery);
        Assert.isTrue(num == 0, "产品已被添加，存在编码或名称重复");
    }

    /**
     * 校验标准产品是否存在
     *
     * @param stdProdId 标准产品id
     */
    private void validateStandardProd(Long stdProdId) {
        XiotDevProdVo prodVo = this.getStandardProdById(stdProdId);
        Assert.notNull(prodVo, "标准产品不存在或标准产品id错误");
    }

    /**
     * 判断是否有指定的产品品类
     *
     * @param prodTypeId 产品品类id
     */
    private void validateProdType(Long prodTypeId) {
        LambdaQueryWrapper<XiotDevProdType> countQuery
                = new LambdaQueryWrapper<>();
        countQuery.eq(XiotDevProdType::getProdTypeId, prodTypeId)
                .ne(XiotDevProdType::getParentId, DeviceConstant.ROOT_PROD_TYPE);
        int num = prodTypeService.count(countQuery);
        Assert.isTrue(num == 1, "产品品类不存在或非具体产品品类");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public XiotDevProd addProductWithStdModel(Long stdProdId, ProdAddVo xiotDevProd, String storePolicy) {
        //校验标准产品是否存在
        validateStandardProd(stdProdId);
        //添加产品
        XiotDevProd prod = addProduct(xiotDevProd);
        //拷贝标准物模型
        XiotDevProdModel model = prodModelService.getLatestProdModel(stdProdId);
        Assert.notNull(model, () -> "选择的标准产品未找到有效的物模型，请检查");
        XiotDevProdModelVo initProdModel = prodModelService.getInitProdModel(prod.getProdId(), prod.getProdNo(), storePolicy);
        String newMetaSataStr = ProdUtils.copyProfiles(initProdModel.getProdModel(), model.getProdModel());
        initProdModel.setProdModel(newMetaSataStr);
        prodModelService.addProdModel(initProdModel, prod.getProdNo());
        return prod;

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DataSourceTransactional(transactionManagers = {"dataSourceTransactionManager", "emqTransactionManager"})
    public XiotDevProd addProduct(ProdAddVo prodAddVo) {
        XiotDevProd prodDto;
        //检验产品品类是否存在
        validateProdType(prodAddVo.getProdTypeId());
        //验证产品编码和名称是否重复
        validateProdNameAndNo(prodAddVo.getProdName(), prodAddVo.getProdNo());
        //添加产品
        prodDto = new XiotDevProd();
        BeanUtils.copyProperties(prodAddVo, prodDto);
        prodDto.setTenantId(BizContext.getTenantId());
        prodDto.setIsStandard(DeviceConstant.IS_NOT_STANDARD);
        prodDto.insert();
        //添加权限
        permsService.bindProduct(prodDto.getProdId(), BizContext.getUserId());
        //添加mqtt用户
        addMqttUser(prodAddVo);
        return prodDto;
    }

    private void addMqttUser(ProdAddVo prodAddVo) {
        //mqtt 一型一密插入mqtt用户表
        if (DeviceConstant.MQTT_NETWORK_TYPE == prodAddVo.getNetworkType()) {
            Assert.notNull(prodAddVo.getVerifyType(), "添加mqtt产品异常：验证类型为空");
            if (DeviceConstant.MQTT_VERIFY_TYPE_BY_PROD == prodAddVo.getVerifyType()) {
                mqttUserService.addOrUpdateNormalUser(prodAddVo.getProdNo(), prodAddVo.getProdKey(), prodAddVo.getSalt());
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DataSourceTransactional(transactionManagers = {"dataSourceTransactionManager", "emqTransactionManager"})
    public void deleteProduct(Long prodId) {
        //判断是否有设备
        Assert.isTrue(ifHaveDevice(prodId), "删除产品失败：产品下存在设备无法删除");
        XiotDevProd prod = super.getById(prodId);
        //删除产品
        prodMapper.deleteById(prodId);
        //删除权限
        permsService.unbindProduct(prodId, BizContext.getUserId());
        //删除物模型
        prodModelService.remove(Wrappers.<XiotDevProdModel>lambdaQuery().eq(XiotDevProdModel::getProdId, prodId));
        //删除mqtt用户
        if (prod != null) {
            deleteMqttUser(prod);
        }
    }

    private void deleteMqttUser(XiotDevProd prod) {
        if (DeviceConstant.MQTT_NETWORK_TYPE == prod.getNetworkType()) {
            Assert.notNull(prod.getVerifyType(), () -> {
                log.error("删除mqtt产品失败：验证类型为空请检查");
                return "系统错误";
            });
            if (prod.getVerifyType() != null && prod.getVerifyType() == DeviceConstant.MQTT_VERIFY_TYPE_BY_PROD) {
                mqttUserService.deleteMqttUser(prod.getProdNo());
            }
        }
    }


    @Override
    public List<XiotDevProdVo> getHaveDeviceProd(Wrapper<XiotDevDevice> qw, Long prodTypeId) {
        List<XiotDevProdDto> dtoList = this.baseMapper.getHaveDeviceProd(qw, prodTypeId);
        return BeanCopyUtil.copyListProperties(dtoList, XiotDevProdVo::new);
    }

    /**
     * 判断是否关联产品
     */
    private boolean ifHaveDevice(Long prodId) {
        LambdaQueryWrapper<XiotDevDevice> qw = Wrappers.<XiotDevDevice>lambdaQuery().eq(XiotDevDevice::getProdId, prodId);
        Integer count = devDeviceMapper.selectCount(qw);
        return count == 0;
    }

    @Override
    public Page<XiotDevProdVo> pageProd(Page<XiotDevProdDto> page, XiotDevProdVo xiotDevProdVo, UserDomain domain) {
        //List<Long> permIdList = permsService.getPermList(XiotDevConstant.DEV_PERM_TYPE_PRODUCT, domain);
        //if (permIdList.isEmpty()) {
        //    return new Page<>(pageByDateTime.getCurrent(), pageByDateTime.getSize());
        //}
        Set<Long> prodIdSet = tagRelService.getDevOrProdIdQuery(xiotDevProdVo.getTagId(), XiotDevConstant.DEV_PERM_TYPE_PRODUCT);
        if (CollectionUtils.isNotEmpty(xiotDevProdVo.getTagId()) && CollectionUtils.isEmpty(prodIdSet)) {
            return new Page<>(page.getCurrent(), page.getSize());
        }
        QueryWrapper<XiotDevProd> qw = new QueryWrapper<>();
        qw.eq(null != xiotDevProdVo.getProdTypeId(), "prod.prod_type_id", xiotDevProdVo.getProdTypeId())
                .like(!StringUtils.isNullOrEmpty(xiotDevProdVo.getProdName()), "prod.prod_name", xiotDevProdVo.getProdName())
                .in(CollectionUtils.isNotEmpty(prodIdSet), "prod.prod_id", prodIdSet)
                .eq("prod.is_standard", DeviceConstant.IS_NOT_STANDARD)
                //.in("prod.prod_id", permIdList)
                .eq("prod.is_delete", DeviceConstant.NOT_DELETE);
        return getPage(page, qw);
    }

    @Override
    public Page<XiotDevProdVo> pageStandard(Page<XiotDevProdDto> page, Long prodTypeId, String prodName) {
        QueryWrapper<XiotDevProd> qw = Wrappers.<XiotDevProd>query()
                .eq(prodTypeId != null, "prod.prod_type_id", prodTypeId);
        qw.lambda()
                .eq(XiotDevProd::getIsStandard, DeviceConstant.IS_STANDARD)
                .like(!StringUtil.isEmpty(prodName), XiotDevProd::getProdName, prodName);
        return getPage(page, qw);
    }

    @Override
    public Page<XiotDevProdVo> getPage(Page<XiotDevProdDto> page, Wrapper<XiotDevProd> qw) {
        page = this.baseMapper.getPage(page, qw);
        Page<XiotDevProdVo> voPage = PageUtils.init(page, XiotDevProdVo::new);
        for (XiotDevProdVo record : voPage.getRecords()) {
            Integer count = devDeviceMapper.selectCount(Wrappers.<XiotDevDevice>lambdaQuery()
                    .eq(XiotDevDevice::getProdId, record.getProdId())
                    .eq(XiotDevDevice::getIsDelete, DeviceConstant.NOT_DELETE));
            record.setDeviceNum(count);
        }
        return voPage;
    }

    @Override
    public XiotDevProdVo getStandardProdById(Long id) {
        QueryWrapper<XiotDevProd> qw = Wrappers.<XiotDevProd>query()
                .eq("prod.is_standard", DeviceConstant.IS_STANDARD)
                .eq("prod.prod_id", id);
        XiotDevProdDto prodDto = this.baseMapper.getStandardProdById(qw);
        XiotDevProdVo prodVo = new XiotDevProdVo();
        BeanUtils.copyProperties(prodDto, prodVo);
        return prodVo;
    }

    @Override
    public List<XiotDevProdVo> getHaveDeviceProdByPerms(String userType, Long userId, Long prodTypeId) {
        List<XiotDevProdDto> dtoList = this.baseMapper.getHaveDeviceProdByPerm(userType, userId, prodTypeId);
        return BeanCopiers.copyWithCollection(dtoList, XiotDevProdVo::new);
    }

    @Override
    public List<XiotDevProdVo> getProdByDevId(List<Long> devIds, Long prodTypeId) {
        List<XiotDevProdDto> dtoList = this.baseMapper.getProdByDevId(devIds, prodTypeId);
        return BeanCopiers.copyWithCollection(dtoList, XiotDevProdVo::new);
    }

    @Override
    public XiotDevProdDto findById(Long id) {
        return this.baseMapper.findById(id);
    }

    @Override
    public XiotDevProdDto findByNo(String prodNo) {
        return this.baseMapper.findByNo(prodNo);
    }
}
