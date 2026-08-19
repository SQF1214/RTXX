package com.goodyear.xiot.system.srv.web.frontend.user.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotSystemUsergroupService;
import com.goodyear.xiot.system.srv.service.XiotSystemUsergroupUserService;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.RUtils;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.vo.XiotSystemUserVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemUsergroupVo;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotSystemUsergroupService;
import com.goodyear.xiot.system.srv.service.XiotSystemUsergroupUserService;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.RUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Transactional
@RestController
@RequestMapping("/user/group")
public class XiotSystemUsergroupController extends SystemBaseController {

    @Autowired // NOSONAR
    private XiotSystemUsergroupService usergroupService;
    @Autowired // NOSONAR
    private XiotSystemUsergroupUserService usergroupUserService;


    @RequestMapping(value="/list",method=RequestMethod.GET)
    public R<Page<XiotSystemUsergroupVo>> getList(@RequestParam(value = "current", defaultValue = "0")Long current,
                                                  @RequestParam(value = "size", defaultValue = "10")Long size,
                                                  @RequestParam(value = "keyword",required = false)String keyword){
        Page checkPage = checkPage(current,size);
        Page<XiotSystemUsergroupVo> voPage=usergroupService.getPage(checkPage.getCurrent(),checkPage.getSize(), BizContext.getUserId(), keyword);
        return successRWithData(voPage);
    }
    @RequestMapping(value="/add",method=RequestMethod.POST)
    @OperatorLog(operation ="添加用户组")
    public R<XiotSystemUsergroupVo> add(@Validated @RequestBody XiotSystemUsergroupVo input){
        input.setCreateBy(BizContext.getUserId());
        XiotSystemUsergroupVo output=usergroupService.addGroup(input);
        return successRWithData(output);
    }


    @RequestMapping(value="/update",method=RequestMethod.POST)
    @OperatorLog(operation ="更新用户组")
    public R<XiotSystemUsergroupVo> update(@Validated @RequestBody XiotSystemUsergroupVo input){
        input.setCreateBy(BizContext.getUserId());
        XiotSystemUsergroupVo output=usergroupService.updateGroup(input);
        return successRWithData(output);
    }


    @RequestMapping(value="/delete",method=RequestMethod.POST)
    @OperatorLog(operation ="删除用户组")
    public R<String> delete(@RequestParam("id")Long input){
        usergroupService.deleteGroup(input);
        return successRWithData("删除成功");
    }

    @RequestMapping(value="/user/list",method=RequestMethod.POST)
    public R<Page<XiotSystemUserVo>> getList(@RequestParam(value = "current", defaultValue = "0")Long current,
                                             @RequestParam(value = "size", defaultValue = "10")Long size,
                                             @RequestParam(value = "groupId")Long groupId,
                                             @RequestParam(value = "keyword",required = false)String keyword){
        Page checkPage = checkPage(current,size);
        Page<XiotSystemUserVo> userVoPage=usergroupUserService.getPage(checkPage.getCurrent(),checkPage.getSize(),groupId,keyword);
        return successRWithData(userVoPage);
    }

    @RequestMapping(value="/user/add",method=RequestMethod.POST)
    @OperatorLog(operation ="添加用户到用户组")
    public R addUsers(@RequestParam("groupId")Long groupId,@RequestParam("userIds") ArrayList<Long> userIds){
        if (groupId<0 || userIds.size()==0){
            throwParamException();
        }
        // 注释掉判断用户已经存在的校验  后面插入会自行校验
        //List list = usergroupUserService.getList(groupId,userIds);
        //if(list!=null&&list.size()>0){
        //    throwUserDuplicateException();
        //}
        return RUtils.checkResults(usergroupUserService.insertUser2Group(groupId,userIds), RUtils.OperaType.insert);
    }

    @RequestMapping(value="/user/delete",method=RequestMethod.POST)
    @OperatorLog(operation ="从用户组中删除用户")
    public R delUsers(@RequestParam("groupId")Long groupId,@RequestParam("userIds") ArrayList<Long>  userIds){
        if (groupId<0 || userIds.size()==0){
            throwParamException();
        }
        return RUtils.checkResults(usergroupUserService.removeUserFromGroup(groupId,userIds), RUtils.OperaType.delete);
    }
}
