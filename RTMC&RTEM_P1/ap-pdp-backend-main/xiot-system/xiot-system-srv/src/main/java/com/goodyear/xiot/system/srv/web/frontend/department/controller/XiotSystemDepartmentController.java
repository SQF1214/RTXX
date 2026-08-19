package com.goodyear.xiot.system.srv.web.frontend.department.controller;



import com.goodyear.xiot.system.srv.service.XiotSystemDepartmentService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDepartmentVo;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotSystemDepartmentService;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.RUtils;
import com.goodyear.xiot.system.srv.web.frontend.department.entity.XiotSystemDepartment;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 部门信息表 用来存放部门信息。 前端控制器
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
@RestController
@RequestMapping(value="/system/department",method= RequestMethod.POST)
public class XiotSystemDepartmentController extends SystemBaseController {
    @Autowired // NOSONAR
    private XiotSystemDepartmentService departmentService;

    /**
     * 获取部门树
     * @return
     */
    @RequestMapping(value="/tree",method=RequestMethod.POST)
    //@RequiresPermissions("sys:dept:list")
    public R<List<XiotSystemDepartmentVo>> getDepartmentTree(){
        List<XiotSystemDepartment> departmentList = departmentService.list();
        List<XiotSystemDepartmentVo> voList= BeanCopyUtil.copyListProperties(departmentList, XiotSystemDepartmentVo::new);

        R<List<XiotSystemDepartmentVo>> r=new R<>();
        r.setCode(R.SUCCESS);
        r.setData(voList);
        return r;
    }


    @RequestMapping(value="/detail",method=RequestMethod.POST)
    //@RequiresPermissions("sys:dept:list")
    public R<XiotSystemDepartmentVo> getDepartmentInfo(@RequestParam("id")Long departmentId ){
        numberCheck(departmentId, 0, "");

        XiotSystemDepartment department=departmentService.getById(departmentId);
        XiotSystemDepartmentVo departmentVo=new XiotSystemDepartmentVo();
        BeanCopyUtil.copyProperties(department,departmentVo);


        R r=new R<>();
        r.setCode(R.SUCCESS);
        r.setData(departmentVo);
        return r;

    }

    @RequestMapping(value="/subList",method=RequestMethod.POST)
    //@RequiresPermissions("sys:dept:list")
    public R<List<XiotSystemDepartmentVo>> getDepartmentInfoList(@RequestParam("id")Long parentId ){
        numberCheck(parentId, 0, "");
        List<XiotSystemDepartmentVo> voList=departmentService.getListByParentId(parentId);

        R r=new R<>();
        r.setCode(R.SUCCESS);
        r.setData(voList);
        return r;
    }


    @OperatorLog(operation ="添加部门")
    @RequestMapping(value="/add",method=RequestMethod.POST)
    //@RequiresPermissions("sys:dept:add")
    public R add(@Validated @RequestBody XiotSystemDepartmentVo departmentVo){

        XiotSystemDepartment department=new XiotSystemDepartment();
        BeanCopyUtil.copyProperties(departmentVo,department);
        return RUtils.checkResults(departmentService.addDepartment(department), RUtils.OperaType.insert);
    }


    /**
     * 更新
     * @param
     * @return
     */
    @OperatorLog(operation ="更新部门信息")
    @RequestMapping(value="/update",method=RequestMethod.POST)
    //@RequiresPermissions("sys:dept:update")
    public R update(@Validated @RequestBody XiotSystemDepartmentVo departmentVo){
        numberCheck(departmentVo.getDepartmentId(), 0, "");

        XiotSystemDepartment department=new XiotSystemDepartment();
        BeanCopyUtil.copyProperties(departmentVo,department);
        return RUtils.checkResults(departmentService.updateDepartment(department), RUtils.OperaType.update);
    }


    @OperatorLog(operation ="删除部门信息")
    @RequestMapping(value="/delete",method=RequestMethod.POST)
    //@RequiresPermissions("sys:dept:deleteById")
    public R delete(@RequestParam("ids") ArrayList<Long> ids){
        if (ids==null || ids.size()<=0){
            throwParamException();
        }
        return RUtils.checkResults( departmentService.deleteDepartmentByIds(ids), RUtils.OperaType.delete);
    }


}
