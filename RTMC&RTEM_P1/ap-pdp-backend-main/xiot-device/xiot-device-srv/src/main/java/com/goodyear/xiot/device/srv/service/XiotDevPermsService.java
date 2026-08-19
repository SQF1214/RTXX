package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.vo.XiotDevDeviceVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevPermsVo;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.entity.XiotDevPerms;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 权限控制表 服务类
 * </p>
 *
 * @author SPF
 * @since 2021-12-11
 */
public interface XiotDevPermsService extends IService<XiotDevPerms> {
    List<String> PERM_TYPES = new ArrayList<String>() {{ // NOSONAR
        add(XiotDevConstant.DEV_PERM_TYPE_DEVICE); // NOSONAR
        add(XiotDevConstant.DEV_PERM_TYPE_PRODUCT); // NOSONAR
    }}; // NOSONAR

    List<String> USER_TYPES = new ArrayList<String>() {{ // NOSONAR
        add(XiotDevConstant.DEV_PERM_TYPE_USER); // NOSONAR
        add(XiotDevConstant.DEV_PERM_TYPE_USERGROUP); // NOSONAR
    }}; // NOSONAR

    /**
     * 获取产品/设备的权限id
     *
     * @param permType   类型 product/device
     * @param userDomain
     * @return
     */
    List<Long> getPermList(String permType, UserDomain userDomain);

    /**
     * 判断当前用户是否是租户
     *
     * @param domain
     * @return
     */
    Boolean isTenant(UserDomain domain);

    /**
     * 添加权限查询sql
     * @param qw
     * @param domain
     * @param column
     * @param <T>
     */
    <T> void addPermSelect(QueryWrapper<T> qw, UserDomain domain, String column);

    /**
     * 转移设备绑定(用户）
     *
     * @param oldUserId
     * @param newUserId
     * @param devId
     */
    void transferDevice(Long oldUserId, Long newUserId, Long devId);

    /**
     * 解绑设备（通用）
     *
     * @param userType      user/usergroup
     * @param userOrGroupId 用户id/用户组id
     * @param permType      device/product
     * @param devIdOrProdId 设备idList/产品prodIdList
     */
    void unbindDevice(String userType, Long userOrGroupId, String permType, List<Long> devIdOrProdId);

    /**
     * 绑定设备（用户）
     *
     * @param devId
     * @param userId
     */
    void userBindDevice(Long devId, Long userId);

    /**
     * 批量绑定设备（用户）
     *
     * @param devId
     * @param userId
     */
    void userBindDeviceList(List<Long> devId, Long userId);


    /**
     * 绑定产品（用户）
     *
     * @param prodId
     * @param userId
     */
    void bindProduct(Long prodId, Long userId);

    /**
     * 解绑产品（用户）
     *
     * @param prodId
     * @param userId
     */
    void unbindProduct(Long prodId, Long userId);


    /**
     * 根据用户/用户组id获取设备
     *
     * @param page
     * @param xiotDevPermsVo
     * @param userType       user/usergroup
     * @return
     */
    Page<XiotDevDeviceVo> getDeviceByUserOrGroupId(Page<XiotDevDeviceDto> page, XiotDevPermsVo xiotDevPermsVo, String userType);

    /**
     * 根据用户/用户组id 获取设备idList
     *
     * @param userType      user/usergroup
     * @param userOrGroupId 用户id/用户组id
     * @param permType      device/product
     * @return
     */
    List<Long> getDevIdList(String userType, Long userOrGroupId, String permType);

    /**
     * 获取解绑后的设备（用户）
     *
     * @param page
     * @param xiotDevPermsVo
     * @return
     */
    Page<XiotDevDeviceVo> getUserUnbindDevice(Page<XiotDevDeviceDto> page, XiotDevPermsVo xiotDevPermsVo);


    /**
     * 获取用户权限下未绑定的设备id
     * 用户和设备是一对多
     *
     * @return
     */
    List<Long> getUserUnBindDevIds();

    /**
     * 批量绑定设备（用户组）
     *
     * @param deviceId
     * @param groupId
     */
    void groupBindDeviceList(List<Long> deviceId, Long groupId);

    /**
     * 设备分享（用户组）
     *
     * @param targetId
     * @param devId
     */
    void shareDeviceBind(List<Long> targetId, Long devId);

    /**
     * 解绑设备（用户组）
     *
     * @param devId
     * @param groupId
     */
    void unbindGroupDevice(List<Long> devId, Long groupId);

    /**
     * 获取解绑后的设备（用户组）
     *
     * @param page
     * @param xiotDevPermsVo
     * @return
     */
    Page<XiotDevDeviceVo> getGroupUnbindDevice(Page<XiotDevDeviceDto> page, XiotDevPermsVo xiotDevPermsVo);

    /**
     * 获取被指定用户组绑定了的设备
     * 用户组和设备多对多
     *
     * @param groupId
     * @return
     */
    List<Long> getUserGroupUnBindDevIds(Long groupId);

}
