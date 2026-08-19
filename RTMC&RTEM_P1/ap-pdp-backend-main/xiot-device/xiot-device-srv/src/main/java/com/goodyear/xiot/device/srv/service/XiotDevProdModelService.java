package com.goodyear.xiot.device.srv.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModelDataVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModelVo;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 产品物模型表 服务类
 * </p>
 *
 * @author SPF
 * @since 2021-12-10
 */
public interface XiotDevProdModelService extends IService<XiotDevProdModel> {
    /**
     * 获取最新的产品物模型
     *
     * @param prodId
     * @return
     */
    XiotDevProdModel getLatestProdModel(Long prodId);

    XiotDevProdModel getLatestProdModel(String tenantId,String prodNo);

    List<XiotDevProdModelDataVo> getByDevIds(ArrayList<Long> devIds);

     XiotDevProdModel addProdModel(XiotDevProdModelVo xiotDevProdModelVo,String prodNo) ;


    XiotDevProdModelVo getInitProdModel(Long prodId, String prodNo, String storePolicy);
}
