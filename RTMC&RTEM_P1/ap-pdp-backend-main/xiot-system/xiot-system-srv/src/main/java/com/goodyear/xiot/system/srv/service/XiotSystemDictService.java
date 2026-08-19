package com.goodyear.xiot.system.srv.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import com.goodyear.xiot.system.srv.web.frontend.dict.entity.XiotSystemDict;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 字典表  服务类
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
public interface XiotSystemDictService extends IService<XiotSystemDict> {

    Page<XiotSystemDictVo> getVoList(Page<XiotSystemDict> page, String type);

    List<XiotSystemDictVo> getDictByType(String type);


    List<XiotSystemDictVo> getTypeList();

//    List<XiotSystemDictVo> getVoListByType(String type);

    int addDict(XiotSystemDict dict);

    int updateDict(XiotSystemDict dict);

    int deleteByIds(ArrayList<Long> ids);

    String getNameByTypeAndValue(String type, String key);

    List<XiotSystemDict> getValuesForType(String type);
}
