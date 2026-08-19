package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.service.XiotDevProdTypeService;
import com.goodyear.xiot.base.utils.BeanCopiers;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdTypeDto;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdTypeVo;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.entity.XiotDevProdType;
import com.goodyear.xiot.device.srv.mapper.XiotDevProdTypeMapper;
import com.goodyear.xiot.device.srv.service.XiotDevProdTypeService;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * <p>
 * 产品类型表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
@Service
public class XiotDevProdTypeServiceImpl extends ServiceImpl<XiotDevProdTypeMapper, XiotDevProdType> implements XiotDevProdTypeService {


    @Override
    public List<XiotDevProdTypeVo> getHaveDeviceProdType(QueryWrapper<XiotDevDevice> qw) {
        qw.eq("device.is_delete", DeviceConstant.NOT_DELETE);
        qw.eq("prod.is_delete", DeviceConstant.NOT_DELETE);
        qw.eq("prod.is_standard", DeviceConstant.IS_NOT_STANDARD);
        List<XiotDevProdTypeDto> dtoList = this.baseMapper.getHaveDeviceProdType(qw);
        return getChildAndFatherProdType(dtoList);
    }

    @Override
    public List<XiotDevProdTypeVo> getHaveProdProdType(Wrapper<XiotDevProd> qw) {
        List<XiotDevProdTypeDto> dtoList = this.baseMapper.getHaveProdProdType(qw);
        return getChildAndFatherProdType(dtoList);
    }

    @Override
    public List<XiotDevProdTypeVo> getHaveDeviceProdTypeByPerm(String userType, Long userId) {
        List<XiotDevProdTypeDto> dtoList = this.baseMapper.getHaveDeviceProdTypeByPerm(userType, userId);
        return getChildAndFatherProdType(dtoList);
    }

    @Override
    public List<XiotDevProdTypeVo> getProdTypeByDevIds(Collection<Long> devIds) {
        List<XiotDevProdTypeDto> dtoList = this.baseMapper.getProdTypeByDevIds(devIds);
        return getChildAndFatherProdType(dtoList);
    }

    /**
     * 获取父子级产品类型
     *
     * @param dtoList
     * @return
     */
    public List<XiotDevProdTypeVo> getChildAndFatherProdType(List<XiotDevProdTypeDto> dtoList) {
        Set<Long> idSet = new HashSet<>();
        //产品类型只有两级，可以使用这个方法获取父=级
        dtoList.forEach(e -> {
            idSet.add(e.getProdTypeId());
            idSet.add(e.getParentId());
        });
        if (CollectionUtils.isEmpty(idSet)) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<XiotDevProdType> prodTypeQw = Wrappers.<XiotDevProdType>lambdaQuery()
                .in(XiotDevProdType::getProdTypeId, idSet);
        List<XiotDevProdType> list = this.list(prodTypeQw);
        return BeanCopiers.copyWithCollection(list, XiotDevProdTypeVo::new);
    }
}
