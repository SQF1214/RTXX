package com.goodyear.xiot.system.srv.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.api.model.vo.XiotSystemUsergroupVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemUsergroup;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
public interface XiotSystemUsergroupService extends IService<XiotSystemUsergroup> {

    Page<XiotSystemUsergroupVo> getPage(Long current, Long size, Long userId, String keyword);

    XiotSystemUsergroupVo addGroup(XiotSystemUsergroupVo input);

    XiotSystemUsergroupVo updateGroup(XiotSystemUsergroupVo input);

    void deleteGroup(Long input);
}
