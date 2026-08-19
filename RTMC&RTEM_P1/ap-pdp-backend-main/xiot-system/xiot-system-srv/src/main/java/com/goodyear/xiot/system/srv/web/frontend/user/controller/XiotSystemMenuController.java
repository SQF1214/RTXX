package com.goodyear.xiot.system.srv.web.frontend.user.controller;

import com.goodyear.xiot.system.srv.entity.XiotSystemMenu;
import com.goodyear.xiot.system.srv.service.XiotSystemMenuService;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.RUtils;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.vo.XiotSystemMenuVo;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.srv.entity.XiotSystemMenu;
import com.goodyear.xiot.system.srv.service.XiotSystemMenuService;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.RUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 菜单管理 前端控制器
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Transactional
@RestController
@RequestMapping("/user/menu")
public class XiotSystemMenuController extends SystemBaseController {

    @Autowired // NOSONAR
    private XiotSystemMenuService menuService;

    @RequestMapping(value="/tree",method=RequestMethod.GET)
    public R<List<XiotSystemMenuVo>> tree(){

        List<XiotSystemMenu> menuList = menuService.getList();
        List<XiotSystemMenuVo> voList= BeanCopyUtil.copyListProperties(menuList,XiotSystemMenuVo::new);

        R<List<XiotSystemMenuVo>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(voList);
        return r;
    }

    @RequestMapping(value="/sublist",method=RequestMethod.POST)
    public R<List<XiotSystemMenuVo>> list(@RequestParam("parentId")Long parentId){
        numberCheck(parentId, 0, "");
        List<XiotSystemMenuVo> voList= menuService.getListByParentId(parentId);
        R r=new R();
        r.setCode(R.SUCCESS);
        r.setData(voList);
        return r;
    }


    @RequestMapping(value="/update",method=RequestMethod.POST)
    @OperatorLog(operation ="更新菜单")
    public R  update(@Validated @RequestBody XiotSystemMenuVo menuVo){
        numberCheck(menuVo.getMenuId(), 0, "");

        XiotSystemMenu menu=new XiotSystemMenu();
        BeanCopyUtil.copyProperties(menuVo,menu);

        return RUtils.checkResults(menuService.updateMenu(menu), RUtils.OperaType.update);
    }


    @RequestMapping(value="/add",method=RequestMethod.POST)
    @OperatorLog(operation ="添加菜单")
    public R  addMenu(@Validated @RequestBody XiotSystemMenuVo menuVo){
        numberCheck(menuVo.getMenuId(), 0, "");

        XiotSystemMenu menu=new XiotSystemMenu();
        BeanCopyUtil.copyProperties(menuVo,menu);

        return successRWithData(menuService.addMenu(menu));
    }
}
