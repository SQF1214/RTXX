package com.goodyear.xiot.system.srv.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemDictMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemDictService;
import com.goodyear.xiot.system.srv.web.frontend.dict.entity.XiotSystemDict;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 字典表  服务实现类
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
@Service
public class XiotSystemDictServiceImpl extends ServiceImpl<XiotSystemDictMapper, XiotSystemDict> implements XiotSystemDictService {

    @Resource
    private XiotSystemDictMapper dictMapper;

    @Override
    public Page<XiotSystemDictVo> getVoList(Page page, String type) {
        QueryWrapper<XiotSystemDictVo> queryWrapper=this.queryWrapper();
        if (!StringUtil.isEmpty(type)){
            queryWrapper.eq("type",type);
        }
        return this.getVoList(page,queryWrapper);
    }

    private Page<XiotSystemDictVo> getVoList(Page page, QueryWrapper<XiotSystemDictVo> queryWrapper) {
        queryWrapper.orderByAsc("type","sort");
        return dictMapper.getVOList(page,queryWrapper);
    }

    public List<XiotSystemDictVo> getDictByType(String type){
        return dictMapper.getDictByType(type);
    }

    @Override
    public List<XiotSystemDictVo> getTypeList() {
        return dictMapper.getTypeList(BizContext.getTenantId());
    }

//    @Override
//    public List<XiotSystemDictVo> getVoListByType(String type) {
//        QueryWrapper<XiotSystemDictVo> queryWrapper= this.queryWrapper();
//        queryWrapper.eq("type",type);
//        Page result=this.getVoList(new Page(0,Integer.MAX_VALUE),queryWrapper);
//        return result.getRecords();
//    }

    private QueryWrapper<XiotSystemDictVo> queryWrapper(){
        QueryWrapper<XiotSystemDictVo> queryWrapper=new QueryWrapper();
        queryWrapper.eq("b.is_delete",0);
        queryWrapper.and(wapper->wapper.isNull("b.tenant_id").or().eq("b.tenant_id", BizContext.getTenantId()));
       return queryWrapper;
    }

    @Override
    public int addDict(XiotSystemDict dict) {
        if (this.dictExists(dict)){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_DICT_DUP);
        }

        this.save(dict);
        return 1;
    }

    @Override
    public int updateDict(XiotSystemDict dict) {

        if (dictExists(dict)){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_DICT_DUP);
        }
        this.updateById(dict);
        return 1;

    }
    private  boolean dictExists(XiotSystemDict dict){
        QueryWrapper<XiotSystemDict> queryWrapper=new QueryWrapper<XiotSystemDict>();
        queryWrapper.lambda().eq(XiotSystemDict::getType,dict.getType());
        queryWrapper.lambda().eq(XiotSystemDict::getValue,dict.getValue());
        queryWrapper.lambda().eq(XiotSystemDict::getName,dict.getName());
        if (dict.getId()!=null){
            queryWrapper.lambda().ne(XiotSystemDict::getId,dict.getId());
        }
        List<XiotSystemDict> dictList=this.list(queryWrapper);
        return dictList.size()>0;
    }

    @Override
    public int deleteByIds(ArrayList<Long> ids) {
        this.removeByIds(ids);
//        this.deleteByIds(ids);//逻辑删除。因为肯定有别的地方用到的。
        return 1;
    }

    @Override
    public String getNameByTypeAndValue(String type, String value) {
        QueryWrapper<XiotSystemDict> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemDict::getType,type);
        queryWrapper.lambda().eq(XiotSystemDict::getValue,value);
        List<XiotSystemDict> result= this.list(queryWrapper);
        if (result.size()>0){
            return result.get(0).getName();
        }else{
            return null;
        }

    }

    @Override
    public List<XiotSystemDict> getValuesForType(String type) {
        QueryWrapper<XiotSystemDict> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemDict::getType,type);
        return this.list(queryWrapper);
    }
}
