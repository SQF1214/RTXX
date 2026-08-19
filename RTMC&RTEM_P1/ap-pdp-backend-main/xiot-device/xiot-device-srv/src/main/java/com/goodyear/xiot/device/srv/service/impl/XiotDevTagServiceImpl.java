package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.device.srv.service.XiotDevTagService;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevTag;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagRelMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.device.srv.service.XiotDevTagService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 设备表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
@Service
public class XiotDevTagServiceImpl extends ServiceImpl<XiotDevTagMapper, XiotDevTag> implements XiotDevTagService {

    @Resource
    private XiotDevPermsService xiotDevPermsService;
    @Resource
    private XiotDevTagMapper xiotDevTagMapper;
    @Resource
    private XiotDevTagRelMapper xiotDevTagRelMapper;
    @Resource
    private XiotDevDeviceService deviceService;

    @Override
    public List<Long> getUnbindTagDevId(Long tagId) {
        String existsSql = String.format("select 1 from xiot_dev_tag_rel where dev_id is not null and tag_id = %d and xiot_dev_device.id = dev_id", tagId);
        LambdaQueryWrapper<XiotDevDevice> qw = Wrappers.<XiotDevDevice>lambdaQuery().select(XiotDevDevice::getId)
                .notExists(existsSql);
        List<XiotDevDevice> deviceList = deviceService.list(qw);
        return deviceList.stream().map(XiotDevDevice::getId).collect(Collectors.toList());

    }

    @Override
    public List<XiotDevTag> getFilterTagList(UserDomain domain, String type) {
        List<XiotDevTag> list = new ArrayList<>();
        //如果是设备和产品的标签，走原来的逻辑(因为包含用户和用户组权限），其他的走普通的标签查询逻辑
        if (XiotDevConstant.DEV_PERM_TYPE_DEVICE.equals(type) || XiotDevConstant.DEV_PERM_TYPE_PRODUCT.equals(type)) {
            List<Long> permIdList = xiotDevPermsService.getPermList(type, domain);
            if (permIdList.isEmpty()) {
                return list;
            }
            if (XiotDevConstant.DEV_PERM_TYPE_DEVICE.equals(type)) {
                list = this.baseMapper.getDeviceTagList(permIdList);
            } else {
                list = this.baseMapper.getProdTagList(permIdList);
            }
        } else {
            list = this.baseMapper.selectList(Wrappers.<XiotDevTag>lambdaQuery().eq(XiotDevTag::getTagType, type));
        }

        return list;
    }

    @Override
    public List<XiotDevTag> getTagValueList(String key, String type) {
        List<XiotDevTag> list = new ArrayList<>();

        for (XiotDevTag xiotDevTag : xiotDevTagMapper.getTagListByKey(key, type)) {
            list.add(xiotDevTag);
        }

        return list;
    }

    @Override
    public List<XiotDevTag> getByTypeList(String type) {

        List<XiotDevTag> devTags = xiotDevTagMapper.selectList(new QueryWrapper<XiotDevTag>().eq("tag_type", type));

        return devTags;
    }

    @Override
    public int deleteById(Long id) {
        xiotDevTagRelMapper.deleteByTagId(id);
        xiotDevTagMapper.deleteById(id);

        return 0;
    }
}
