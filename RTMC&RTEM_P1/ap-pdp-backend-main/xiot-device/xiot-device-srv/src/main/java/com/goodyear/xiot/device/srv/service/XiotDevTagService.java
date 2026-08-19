package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.entity.XiotDevTag;

import java.util.List;

/**
 * <p>
 * 设备表 服务类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
public interface XiotDevTagService extends IService<XiotDevTag> {
    /**
     * 获取未绑定指定标签的设备Id
     *
     * @param tagId
     * @return
     */
    List<Long> getUnbindTagDevId(Long tagId);

    /**
     * 根据type:product/device 过滤出相应模块的所有标签组（即存在设备/产品的标签组）
     *
     * @param domain
     * @param type
     * @return
     */
    List<XiotDevTag> getFilterTagList(UserDomain domain, String type);


    List<XiotDevTag> getTagValueList(String key,String type);


    List<XiotDevTag> getByTypeList(String type);

    int deleteById(Long id);
}
