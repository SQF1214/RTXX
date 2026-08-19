package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.api.model.vo.XiotSystemUserVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemUser;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.Map;

import java.util.ArrayList;
import java.util.List;
/**
 * <p>
 * 用户信息表 服务类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
public interface XiotSystemUserService extends IService<XiotSystemUser> {

    List<XiotSystemUserVo> getListByDeptId(Long deptId,String search);

    List<String> getMailByRoleNames(List<String> roleNames);

    List<String> getMailByRoleNameAndLogin(List<String> roleNames);

    XiotSystemUser simpleInfoById(Long  userId);

    XiotSystemUserVo getUserDetail(Long userId);

    /**
     * 添加用户（老版本已经存在的，目前也正在使用，为前端提供添加用户接口的方法）
     * @param user
     * @return
     */
    int addUser(XiotSystemUserVo user);

    /**
     * 添加用户（用于为其他微服务模块提供"添加用户"的RPC接口）
     * 20240308，为项目需求增加的方法，从上面的addUser方法改造而来，该方法用于为其他微服务模块提供"添加用户"的RPC接口，
     * 截止代码提交时间，因为老版本的addUser方法经过代码迁移和多次版本变更，已经不够优雅，但为了避免前端接口产生不必要的问题，暂不考虑将这两个方法合并
     * @param user
     * @param roleIdList
     * @return
     */
    XiotSystemUser addUser(XiotSystemUser user, List<Long> roleIdList);

    int updateUser(XiotSystemUserVo userVO);

    int deleteUserById(Long userId);

    int resetPasswordByIds(ArrayList<Long> userIds);

    int disableByIds(ArrayList<Long> userIds);

    int enableByIds(ArrayList<Long> userIds);

    void userCanAdd(String username, String mobile, String mail);

    void userCanUpdate(Long userId, String username, String mobile, String mail);

    String getNameById(Long userId);

    Page<XiotSystemUserVo> getUserPage(Page param, QueryWrapper<XiotSystemUser> queryWrapper);

    /**
     * 获取全部用户信息（全表扫描，不匹配tenantId）
     * @return
     */
    List<XiotSystemUser> getAll();

    /**
     * 根据用户名获取用户信息（全表扫描，不匹配tenantId）
     * @return
     */
    XiotSystemUser getByUserNameFromAll(String userName);

    /**
     * 根据租户id获取默认用户（全表扫描，不匹配tenantId）
     * @return
     */
    XiotSystemUser getDefaultUserByTenantId(Long tenantId);

    void updateLoginInfoById(Long userId, LocalDateTime loginTime);

    Map<Long, String> getUserIdUsernameMap(List<Long> userIds);
}
