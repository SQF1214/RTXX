package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.api.model.vo.XiotSystemUserVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemUsergroupUser;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
public interface XiotSystemUsergroupUserService extends IService<XiotSystemUsergroupUser> {

    List getListByGroupId(Long id);

    Page<XiotSystemUserVo> getPage(Long current, Long size, Long groupId, String keyword);

    int removeUserFromGroup(Long groupId, ArrayList<Long> devIds);

    int insertUser2Group(Long groupId, ArrayList<Long> devIds);

    List<XiotSystemUsergroupUser>  getList(Long groupId,ArrayList<Long> userIds);
}
