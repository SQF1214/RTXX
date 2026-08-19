package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.service.XiotDevTagRelService;
import com.goodyear.xiot.device.api.model.vo.XiotDevTagRelVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevTagStatusVo;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.entity.XiotDevTag;
import com.goodyear.xiot.device.srv.entity.XiotDevTagRel;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagRelMapper;
import com.goodyear.xiot.device.srv.service.XiotDevTagRelService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * <p>
 * 标签关系表表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
@Service
public class XiotDevTagRelServiceImpl extends ServiceImpl<XiotDevTagRelMapper, XiotDevTagRel> implements XiotDevTagRelService {


    @Resource
    private XiotDevTagRelMapper xiotDevTagRelMapper;
    @Resource
    private XiotDevTagMapper xiotDevTagMapper;

    @Override
    public List<XiotDevTagRelVo> getFilterTagRelList(String type, String id) {
        List<XiotDevTagRelVo> list = null;
        if (XiotDevConstant.DEV_PERM_TYPE_DEVICE.equals(type)) {
            list = xiotDevTagRelMapper.selectDevList();
            if (id != null) {
                List<XiotDevTagRelVo> relVoList = list.stream().filter(xiotDevTagRelVo -> xiotDevTagRelVo.getDevId().toString().equals(id)).collect(Collectors.toList());
                list = relVoList;
            }
        } else if (XiotDevConstant.DEV_PERM_TYPE_PRODUCT.equals(type)) {

            list = xiotDevTagRelMapper.selectProdList();
            if (id != null) {
                List<XiotDevTagRelVo> relVoList = list.stream().filter(xiotDevTagRelVo -> xiotDevTagRelVo.getProdId().toString().equals(id)).collect(Collectors.toList());
                list = relVoList;
            }
        } else {
            list = this.baseMapper.findByTagType(type, id);
        }
        return list;
    }

    @Override
    public Set<Long> getDevOrProdIdQuery(List<Long> tagId, String type) {
        if (CollectionUtils.isNotEmpty(tagId)) {
            QueryWrapper<XiotDevTagRel> qw = new QueryWrapper<>();
            if (XiotDevConstant.DEV_PERM_TYPE_PRODUCT.equals(type)) {
                qw.select("distinct prod_id")
                        .in("tag_id", tagId)
                        .isNotNull("prod_id");
                List<XiotDevTagRel> devTagRels = this.baseMapper.selectList(qw);
                return devTagRels.stream().map(XiotDevTagRel::getProdId).collect(Collectors.toSet());
            } else if (XiotDevConstant.DEV_PERM_TYPE_DEVICE.equals(type)) {
                qw.select("distinct dev_id")
                        .in("tag_id", tagId)
                        .isNotNull("dev_id");
                List<XiotDevTagRel> prodTagRels = this.baseMapper.selectList(qw);
                return prodTagRels.stream().map(XiotDevTagRel::getDevId).collect(Collectors.toSet());
            }

        }
        return Collections.emptySet();
    }

    @Override
    public List<XiotDevTagRelVo> getProdList(String tagId) {
        List<XiotDevTagRelVo> list = null;
        list = xiotDevTagRelMapper.selectProdList();
        List<XiotDevTagRelVo> dataList = new ArrayList<>();
        if (tagId != null) {
            List<XiotDevTagRelVo> relVoList = list.stream().filter(xiotDevTagRelVo -> xiotDevTagRelVo.getTagId().toString().equals(tagId)).collect(Collectors.toList());

            for (XiotDevTagRelVo xiotDevTagRelVo : relVoList) {
                XiotDevTagRelVo prodById = xiotDevTagRelMapper.getProdById(xiotDevTagRelVo.getProdId(), xiotDevTagRelVo.getTagId());
                // xiotDevTagRelVo.setCount ( xiotDevTagRelMapper.getProdCount () );
                if (prodById != null) {
                    xiotDevTagRelVo.setProdName(prodById.getProdName());
                    xiotDevTagRelVo.setProdTypeId(prodById.getProdTypeId());
                    xiotDevTagRelVo.setProdId(prodById.getProdId());
                    xiotDevTagRelVo.setProdTypeName(prodById.getProdTypeName());
                    dataList.add(xiotDevTagRelVo);
                }
            }
        }
        return dataList;
    }

    @Override
    public List<XiotDevTagRelVo> getDevList(String tagId) {
        List<XiotDevTagRelVo> list = null;
        list = xiotDevTagRelMapper.selectDevList();
        if (tagId != null) {
            List<XiotDevTagRelVo> relVoList = list.stream().filter(xiotDevTagRelVo -> xiotDevTagRelVo.getTagId().toString().equals(tagId)).collect(Collectors.toList());
            List<XiotDevTagRelVo> dataList = new ArrayList<>();

            for (XiotDevTagRelVo xiotDevTagRelVo : relVoList) {
                XiotDevTagRelVo devById = xiotDevTagRelMapper.getDevById(xiotDevTagRelVo.getDevId(), xiotDevTagRelVo.getTagId());
                if (devById != null) {
                    xiotDevTagRelVo.setDevName(devById.getDevName());
                    xiotDevTagRelVo.setIsEnabled(devById.getIsEnabled());
                    xiotDevTagRelVo.setStatus(devById.getStatus());
                    xiotDevTagRelVo.setProdName(devById.getProdName());
                    xiotDevTagRelVo.setProdTypeId(devById.getProdTypeId());
                    xiotDevTagRelVo.setProdId(devById.getProdId());
                    xiotDevTagRelVo.setProdTypeName(devById.getProdTypeName());
                    // xiotDevTagRelVo.setCount ( xiotDevTagRelMapper.getCount ( ) );
                    //  xiotDevTagRelVo.setStatusCount ( xiotDevTagRelMapper.getStatus ( xiotDevTagRelVo.getDevId ( ) ) );
                    //  xiotDevTagRelVo.setIsEnableCount ( xiotDevTagRelMapper.getStatus ( xiotDevTagRelVo.getDevId ( ) ) );
                    dataList.add(xiotDevTagRelVo);
                }
            }
            list = dataList;
        }
        return list;
    }

    @Override
    public XiotDevTagStatusVo getStatus(String id) {
        // List <XiotDevTagRelVo> devList = xiotDevTagRelMapper.selectDevList ( );
        // List <XiotDevTagRelVo> prodVoList = xiotDevTagRelMapper.selectProdList ( );
        XiotDevTagStatusVo vo = new XiotDevTagStatusVo();
        // QueryWrapper<XiotDevTag> qw = new QueryWrapper <XiotDevTag> ( ).eq ( "id",id);
        XiotDevTag xiotDevTag = xiotDevTagMapper.selectById(id);
        if (xiotDevTag != null) {
            vo.setCreateTime(xiotDevTag.getCreateTime());
            vo.setUpdateTime(xiotDevTag.getUpdateTime());
            if (xiotDevTag.getTagType().equals(XiotDevConstant.DEV_PERM_TYPE_DEVICE)) {
                vo.setCount(xiotDevTagRelMapper.getCount(id));
                vo.setIsEnableCount(xiotDevTagRelMapper.getIsEnabled(id));
                vo.setStatusCount(xiotDevTagRelMapper.getStatus(id));
            } else if (xiotDevTag.getTagType().equals(XiotDevConstant.DEV_PERM_TYPE_PRODUCT)) {
                vo.setProdCount(xiotDevTagRelMapper.getProdCount(id));
            } else {
                vo.setCount(xiotDevTagRelMapper.selectCount(Wrappers.<XiotDevTagRel>lambdaQuery().eq(XiotDevTagRel::getTagId, id)));
            }
            return vo;
        }
        throw new IllegalArgumentException("所要查找的标签不存在");
    }

    @Override
    public List<XiotDevTagRelVo> getTypeList(List<XiotDevTagRelVo> list, Long typeid, String prodName) {
        List<XiotDevTagRelVo> data = list.stream().filter((XiotDevTagRelVo s) -> prodName.contains(s.getProdName()) && typeid.equals(s.getProdTypeId())).collect(Collectors.toList());
        return data;
    }

    @Override
    public List<XiotDevTagRelVo> getDevNameLikeList(List<XiotDevTagRelVo> list, String prodName) {
        List<XiotDevTagRelVo> results = new ArrayList();
        Pattern pattern = Pattern.compile(prodName);
        for (int i = 0; i < list.size(); i++) {
            Matcher matcher = pattern.matcher(list.get(i).getDevName());
            if (matcher.find()) {
                results.add(list.get(i));
            }
        }
        return results;
    }

    @Override
    public XiotDevTagStatusVo getProdNameList(String tagId) {
        List<XiotDevTagRelVo> prodNameList = xiotDevTagRelMapper.getProdNameList(tagId);

        return null;
    }

    @Override
    public List<XiotDevTagRelVo> getDevTypeList(List<XiotDevTagRelVo> devList, Long prodtypeid) {
        List<XiotDevTagRelVo> data = devList.stream().filter((XiotDevTagRelVo s) -> prodtypeid.equals(s.getProdTypeId())).collect(Collectors.toList());
        return data;
    }

    @Override
    public List<XiotDevTagRelVo> getDevNameList(List<XiotDevTagRelVo> devList, Long prodtypeid, Long prodId) {

        List<XiotDevTagRelVo> data = devList.stream().filter((XiotDevTagRelVo s) -> prodtypeid.equals(s.getProdTypeId()) && prodId.equals(s.getProdId())).collect(Collectors.toList());
        return data;
    }

    @Override
    public List<XiotDevTagRelVo> getProdNameList(List<XiotDevTagRelVo> devList, Long prodtypeid, Long prodId) {

        List<XiotDevTagRelVo> data = devList.stream().filter((XiotDevTagRelVo s) -> prodtypeid.equals(s.getProdTypeId()) && prodId.equals(s.getProdId())).collect(Collectors.toList());
        return data;
    }

    @Override
    public List<XiotDevTagRelVo> getProdTypeList(List<XiotDevTagRelVo> prodList, Long prodtypeid) {
        List<XiotDevTagRelVo> data = prodList.stream().filter((XiotDevTagRelVo s) -> prodtypeid.equals(s.getProdTypeId())).collect(Collectors.toList());
        return data;
    }

    @Override
    public List<String> validateRepeat(String tagType, Long tagId, Collection<String> relIds) {
        QueryWrapper<XiotDevTagRel> query = Wrappers.query();
        query.eq("tag_type", tagType);
        query.eq("tag_id", tagId);
        query.in("rel_id", relIds);
        return this.baseMapper.getRelIds(query);
    }
}
