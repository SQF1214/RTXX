package com.goodyear.xiot.system.srv.web.frontend.dict.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotSystemDictService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotSystemDictService;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.RUtils;
import com.goodyear.xiot.system.srv.web.frontend.dict.entity.XiotSystemDict;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;

/**
 * <p>
 * 字典表  前端控制器
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
@RestController
@RequestMapping(value="/system/dict",method= RequestMethod.POST)
public class XiotSystemDictController extends SystemBaseController {

    @Autowired // NOSONAR
    private XiotSystemDictService dictService;

    @RequestMapping(value="/list",method=RequestMethod.POST)
    public R list(@RequestParam(value = "current", defaultValue = "0")Long current, @RequestParam(value = "size", defaultValue = "10")Long size, @RequestParam(value = "type",required = false)String type) {

        Page<XiotSystemDictVo> voPage=dictService.getVoList(checkPage(current, size),type);

        R r=new R();
        r.setCode(R.SUCCESS);
        r.setData(voPage);

        return r;
    }


    @RequestMapping(value="/typelist",method=RequestMethod.POST)
    //@RequiresPermissions("sys:dict:list")
    public R typeList(){
        R r=new R();

        r.setCode(R.SUCCESS);
        r.setData(dictService.getTypeList());

        return r;
    }


//    @RequestMapping(value="/listByType",method=RequestMethod.POST)
//    @Log("字典表类型搜索")
//    @ApiOperation("字典表类型搜索")
//        //@RequiresPermissions("sys:dict:list")
//    public R listByType(@RequestParam("type") String type){
//        if (type==null ||type.length()<=0){
//            throwParamException();
//        }
//        return new R(dictService.getVoListByType(type));
//    }

//
    @RequestMapping(value="/add",method=RequestMethod.POST)
    @OperatorLog(operation ="添加字典表")
    public R add(@Validated @RequestBody XiotSystemDictVo dictVo){
        XiotSystemDict dict=new XiotSystemDict();

        BeanCopyUtil.copyProperties(dictVo,dict);
        dict.setCreateBy(BizContext.getUserId());
        dict.setTenant_id(BizContext.getTenantId());
        return RUtils.checkResults(dictService.addDict(dict), RUtils.OperaType.insert);
    }
    @RequestMapping(value="/update",method=RequestMethod.POST)
    @OperatorLog(operation ="更新字典表")
    //@RequiresPermissions("sys:dict:update")
    public R update(@Validated @RequestBody XiotSystemDictVo dictVo){

        if (dictVo.getId()==null || dictVo.getId()<0){
            throwParamException();
        }
        XiotSystemDict dict=new XiotSystemDict();

        BeanCopyUtil.copyProperties(dictVo,dict);
        return RUtils.checkResults(dictService.updateDict(dict), RUtils.OperaType.update);
    }
//
    @RequestMapping(value="/delete",method=RequestMethod.POST)
    @OperatorLog(operation ="删除字典表")
    public R deleteByIds(@RequestParam("ids") ArrayList<Long> ids){
        if (ids.size()<=0){
            throwParamException();
        }
        return RUtils.checkResults(dictService.deleteByIds(ids), RUtils.OperaType.delete);
    }
//    @RequestMapping(value="/reverseByIds",method=RequestMethod.POST)
//    @Log("恢复字典表")
//    @ApiOperation("恢复字典表")
//    //@RequiresPermissions("sys:dict:update")
//    public R reverseByIds(@RequestBody List ids){
//        return RUtils.checkResults(dictService.reverseByIds(ids), RUtils.OperaType.execute);
//    }
//



}
