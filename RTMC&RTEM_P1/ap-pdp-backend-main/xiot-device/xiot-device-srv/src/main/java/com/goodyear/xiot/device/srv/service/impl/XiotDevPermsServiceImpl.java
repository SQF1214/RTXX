package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.device.srv.service.XiotDevProdService;
import com.goodyear.xiot.system.constant.XiotSystemConstant;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.device.api.exception.DevErrorCodeEnum;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.vo.XiotDevDeviceVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevPermsVo;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevPerms;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.mapper.XiotDevPermsMapper;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.device.srv.service.XiotDevProdService;
import com.goodyear.xiot.system.constant.XiotSystemConstant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 权限控制表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-12-11
 */
@Service
public class XiotDevPermsServiceImpl extends ServiceImpl<XiotDevPermsMapper, XiotDevPerms> implements XiotDevPermsService {


    @Resource
    private XiotDevDeviceService deviceService;
    @Resource
    private XiotDevProdService prodService;

    @Override
    public List<Long> getPermList(String permType, UserDomain domain) {
        QueryWrapper<XiotDevPerms> wrapper = Wrappers.query();
        wrapper.select("distinct perm_id");
        LambdaQueryWrapper<XiotDevPerms> query = wrapper.lambda();
        query.eq(XiotDevPerms::getPermType, permType)
                .eq(XiotDevPerms::getTenantId, domain.getTenantId());
        List<String> roleList = domain.getRoleList();
        //如果不是租户管理员，添加用户和用户组的权限
        if (CollectionUtils.isEmpty(roleList) || !roleList.contains(XiotSystemConstant.TENANT_ROLE)) {
            query.nested(i -> i
                    .and(j -> j.eq(XiotDevPerms::getUserType, XiotDevConstant.DEV_PERM_TYPE_USER).eq(XiotDevPerms::getUserId, domain.getUserId()))
                    .or(CollectionUtils.isNotEmpty(domain.getGroupList()), j -> j.eq(XiotDevPerms::getUserType, XiotDevConstant.DEV_PERM_TYPE_USERGROUP).in(XiotDevPerms::getUserId, domain.getGroupList())));
            List<XiotDevPerms> xiotDevPermsList = this.list(query);
            return xiotDevPermsList.stream().map(XiotDevPerms::getPermId).distinct().collect(Collectors.toList());
            //如果是租户管理员查询所有
        } else {
            if (XiotDevConstant.DEV_PERM_TYPE_DEVICE.equals(permType)) {
                List<XiotDevDevice> deviceList = deviceService.list(Wrappers.<XiotDevDevice>lambdaQuery().select(XiotDevDevice::getId));
                return deviceList.stream().map(XiotDevDevice::getId).collect(Collectors.toList());
            } else if (XiotDevConstant.DEV_PERM_TYPE_PRODUCT.equals(permType)) {
                List<XiotDevProd> prodList = prodService.list(Wrappers.<XiotDevProd>lambdaQuery().select(XiotDevProd::getProdId));
                return prodList.stream().map(XiotDevProd::getProdId).collect(Collectors.toList());
            }
            throw new BusinessException(DevErrorCodeEnum.WRONG_MODULE_TYPE);
        }

    }

    @Override
    public Boolean isTenant(UserDomain domain) {
        List<String> roleList = domain.getRoleList();
        return CollectionUtils.isNotEmpty(roleList) && roleList.contains(XiotSystemConstant.TENANT_ROLE);
    }

    @Override
    public <T> void addPermSelect(QueryWrapper<T> qw, UserDomain domain, String column) {
        String groupStr = domain.getGroupList().stream().map(e -> e + "").collect(Collectors.joining(","));
        //非租户管理员不需要权限查询
        qw.and(!isTenant(domain), e -> e.apply(column + " IN (select distinct perm_id from xiot_dev_perms where perm_type = 'device' and ((user_id = {0} and user_type = 'user') or (user_id in ({1}) and user_type = 'user_group')))",
                domain.getUserId(), groupStr)
        );
    }


    @Transactional(rollbackFor = Exception.class)
    @Override
    public void transferDevice(Long oldUserId, Long newUserId, Long devId) {
        UpdateWrapper<XiotDevPerms> uw = new UpdateWrapper<>();
        uw.lambda().set(XiotDevPerms::getUserId, newUserId)
                .eq(XiotDevPerms::getPermType, XiotDevConstant.DEV_PERM_TYPE_DEVICE)
                .eq(XiotDevPerms::getPermId, devId)
                .eq(XiotDevPerms::getUserType, XiotDevConstant.DEV_PERM_TYPE_USER)
                .eq(XiotDevPerms::getUserId, oldUserId);
        this.update(uw);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void unbindDevice(String userType, Long userOrGroupId, String permType, List<Long> devIdOrProdId) {
        Assert.isTrue(PERM_TYPES.contains(permType), "权限类型传入错误请检查");
        Assert.isTrue(USER_TYPES.contains(userType), "用户类型传入错误请检查");
        this.remove(Wrappers.<XiotDevPerms>lambdaQuery()
                .eq(XiotDevPerms::getTenantId, BizContext.getTenantId())
                .eq(XiotDevPerms::getUserType, userType)
                .eq(XiotDevPerms::getUserId, userOrGroupId)
                .eq(XiotDevPerms::getPermType, permType)
                .in(XiotDevPerms::getPermId, devIdOrProdId));
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void userBindDevice(Long devId, Long userId) {
        XiotDevPerms perms = new XiotDevPerms();
        perms.setTenantId(BizContext.getTenantId());
        perms.setUserType(XiotDevConstant.DEV_PERM_TYPE_USER);
        perms.setUserId(userId);
        perms.setPermType(XiotDevConstant.DEV_PERM_TYPE_DEVICE);
        perms.setPermId(devId);
        perms.insert();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void userBindDeviceList(List<Long> devIdList, Long userId) {
        devIdList.forEach(e -> this.userBindDevice(e, userId));
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void bindProduct(Long prodId, Long userId) {
        //添加权限
        XiotDevPerms perms = new XiotDevPerms();
        perms.setTenantId(BizContext.getTenantId());
        perms.setUserType(XiotDevConstant.DEV_PERM_TYPE_USER);
        perms.setUserId(userId);
        perms.setPermType(XiotDevConstant.DEV_PERM_TYPE_PRODUCT);
        perms.setPermId(prodId);
        perms.insert();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void unbindProduct(Long prodId, Long userId) {
        this.remove(Wrappers.<XiotDevPerms>lambdaQuery()
                .eq(XiotDevPerms::getTenantId, BizContext.getTenantId())
                .eq(XiotDevPerms::getUserType, XiotDevConstant.DEV_PERM_TYPE_USER)
                .eq(XiotDevPerms::getUserId, userId)
                .eq(XiotDevPerms::getPermType, XiotDevConstant.DEV_PERM_TYPE_PRODUCT)
                .eq(XiotDevPerms::getPermId, prodId));
    }

    @Override
    public Page<XiotDevDeviceVo> getDeviceByUserOrGroupId(Page<XiotDevDeviceDto> page, XiotDevPermsVo xiotDevPermsVo, String userType) {
        List<Long> devIdList = null;
        if (XiotDevConstant.DEV_PERM_TYPE_USER.equals(userType)) {
            devIdList = getDevIdList(XiotDevConstant.DEV_PERM_TYPE_USER, xiotDevPermsVo.getUserId(), XiotDevConstant.DEV_PERM_TYPE_DEVICE);
        } else if (XiotDevConstant.DEV_PERM_TYPE_USERGROUP.equals(userType)) {
            devIdList = getDevIdList(XiotDevConstant.DEV_PERM_TYPE_USERGROUP, xiotDevPermsVo.getGroupId(), XiotDevConstant.DEV_PERM_TYPE_DEVICE);
        } else {
            throw new BusinessException(DevErrorCodeEnum.WRONG_USER_TYPE);
        }
        if (CollectionUtils.isEmpty(devIdList)) {
            return new Page<>(page.getCurrent(), page.getSize());
        }
        return getDeviceVoPage(page, xiotDevPermsVo, devIdList);
    }

    @Override
    public List<Long> getDevIdList(String userType, Long userOrGroupId, String permType) {
        Assert.isTrue(PERM_TYPES.contains(permType), "权限类型传入错误，请检查");
        Assert.isTrue(USER_TYPES.contains(userType), "用户类型传入错误，请检查");
        List<XiotDevPerms> list = this.list(Wrappers.<XiotDevPerms>lambdaQuery()
                .eq(XiotDevPerms::getTenantId, BizContext.getTenantId())
                .eq(XiotDevPerms::getUserType, userType)
                .eq(XiotDevPerms::getUserId, userOrGroupId)
                .eq(XiotDevPerms::getPermType, permType));
        return list.stream().map(XiotDevPerms::getPermId).collect(Collectors.toList());
    }

    @Override
    public Page<XiotDevDeviceVo> getUserUnbindDevice(Page<XiotDevDeviceDto> page, XiotDevPermsVo xiotDevPermsVo) {
        //获取被用户绑定了的设备Id
        List<Long> devIdList = getUserUnBindDevIds();
        if (CollectionUtils.isEmpty(devIdList)) {
            Page<XiotDevDeviceVo> voPage = new Page<>(page.getCurrent(), page.getSize());
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }
        return getDeviceVoPage(page, xiotDevPermsVo, devIdList);
    }

    @Override
    public List<Long> getUserUnBindDevIds() {
        String existsSql = "select 1 from xiot_dev_perms perms where perm_type = 'device' and user_type = 'user' and xiot_dev_device.id = perm_id";
        LambdaQueryWrapper<XiotDevDevice> qw = Wrappers.<XiotDevDevice>lambdaQuery().select(XiotDevDevice::getId)
                .notExists(existsSql);
        List<XiotDevDevice> deviceList = deviceService.list(qw);
        return deviceList.stream().map(XiotDevDevice::getId).collect(Collectors.toList());
    }


    /**
     * @param page
     * @param xiotDevPermsVo
     * @param devIdList
     * @return
     */
    private Page<XiotDevDeviceVo> getDeviceVoPage(Page<XiotDevDeviceDto> page, XiotDevPermsVo xiotDevPermsVo, List<Long> devIdList) {
        QueryWrapper<XiotDevDevice> qw = Wrappers.<XiotDevDevice>query()
                .eq(xiotDevPermsVo.getProdTypeId() != null, "prod_type_id", xiotDevPermsVo.getProdTypeId())
                .eq(xiotDevPermsVo.getProdId() != null, "prod_id", xiotDevPermsVo.getProdId())
                .like(xiotDevPermsVo.getDevName() != null, "dev_name", xiotDevPermsVo.getDevName())
                .in(CollectionUtils.isNotEmpty(devIdList), "id", devIdList)
                .eq("is_delete", DeviceConstant.NOT_DELETE);
        return deviceService.getPage(page, qw);
    }

    /**
     * 设备绑定（用户组）
     *
     * @param deviceId
     * @param groupId
     */
    private void groupBindDevice(Long deviceId, Long groupId) {
        //添加权限
        XiotDevPerms perms = new XiotDevPerms();
        perms.setTenantId(BizContext.getTenantId());
        perms.setUserType(XiotDevConstant.DEV_PERM_TYPE_USERGROUP);
        perms.setUserId(groupId);
        perms.setPermType(XiotDevConstant.DEV_PERM_TYPE_DEVICE);
        perms.setPermId(deviceId);
        perms.insert();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void groupBindDeviceList(List<Long> deviceId, Long groupId) {
        for (Long devId : deviceId) {
            groupBindDevice(devId, groupId);
        }
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public void shareDeviceBind(List<Long> targetId, Long devId) {
        for (Long groupId : targetId) {
            groupBindDevice(devId, groupId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbindGroupDevice(List<Long> devIdList, Long groupId) {
        this.remove(Wrappers.<XiotDevPerms>lambdaQuery()
                .eq(XiotDevPerms::getTenantId, BizContext.getTenantId())
                .eq(XiotDevPerms::getUserType, XiotDevConstant.DEV_PERM_TYPE_USERGROUP)
                .eq(XiotDevPerms::getUserId, groupId)
                .eq(XiotDevPerms::getPermType, XiotDevConstant.DEV_PERM_TYPE_DEVICE)
                .in(XiotDevPerms::getPermId, devIdList));
    }

    @Override
    public Page<XiotDevDeviceVo> getGroupUnbindDevice(Page<XiotDevDeviceDto> page, XiotDevPermsVo xiotDevPermsVo) {
        //获取被当前用户组绑定了的设备Id
        List<Long> devIdList = getUserGroupUnBindDevIds(xiotDevPermsVo.getGroupId());
        if (CollectionUtils.isEmpty(devIdList)) {
            Page<XiotDevDeviceVo> voPage = new Page<>(page.getCurrent(), page.getSize());
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }
        return getDeviceVoPage(page, xiotDevPermsVo, devIdList);
    }

    @Override
    public List<Long> getUserGroupUnBindDevIds(Long groupId) {
        String existsSql = String.format("select 1 from xiot_dev_perms perms where perm_type = 'device' and user_type = 'user_group' and xiot_dev_device.id = perm_id and user_id = %d", groupId);
        LambdaQueryWrapper<XiotDevDevice> qw = Wrappers.<XiotDevDevice>lambdaQuery().select(XiotDevDevice::getId)
                .notExists(existsSql);
        List<XiotDevDevice> deviceList = deviceService.list(qw);
        return deviceList.stream().map(XiotDevDevice::getId).collect(Collectors.toList());
    }

}
