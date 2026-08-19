package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.api.model.vo.XiotDevTagRelVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevTagStatusVo;
import com.goodyear.xiot.device.srv.entity.XiotDevTagRel;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 标签关系表表 服务类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
public interface XiotDevTagRelService extends IService<XiotDevTagRel> {

    List<XiotDevTagRelVo> getFilterTagRelList(String type, String id);

    /**
     * 根据type:product/device 获取标签关系中有指定的tagId的设备/产品Id（即条件查找中，查找包含指定标签id的设备/产品）
     *
     * @param tagId
     * @param module
     * @return
     */
    Set<Long> getDevOrProdIdQuery(List<Long> tagId, String module);

    List<XiotDevTagRelVo> getDevList(String tagId);

    List<XiotDevTagRelVo> getProdList(String tagId);

    XiotDevTagStatusVo getStatus(String id);

    List<XiotDevTagRelVo> getTypeList(List<XiotDevTagRelVo> list, Long type, String prodName);

    List<XiotDevTagRelVo> getDevNameLikeList(List<XiotDevTagRelVo> list, String prodName);

    XiotDevTagStatusVo getProdNameList(String tagId);

    List<XiotDevTagRelVo> getDevTypeList(List<XiotDevTagRelVo> devList, Long prodtypeid);

    List<XiotDevTagRelVo> getDevNameList(List<XiotDevTagRelVo> prodList, Long prodtypeid, Long prodId);
    List<XiotDevTagRelVo> getProdNameList(List<XiotDevTagRelVo> prodList, Long prodtypeid, Long prodId);
    List<XiotDevTagRelVo> getProdTypeList(List<XiotDevTagRelVo> prodList, Long prodtypeid);

    List<String> validateRepeat(String tagType, Long tagId, Collection<String> relIds);
}
