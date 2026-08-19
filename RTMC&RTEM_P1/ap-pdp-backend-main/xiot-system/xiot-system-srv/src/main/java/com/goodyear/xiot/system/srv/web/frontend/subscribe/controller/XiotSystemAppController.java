package com.goodyear.xiot.system.srv.web.frontend.subscribe.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotSystemAppService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemAppVo;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotSystemAppService;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;


/**
 * 应用管理
 *
 * @author goodyear
 * @since 2020-08-24
 */
@RestController
@RequestMapping(value="/system/app",method=RequestMethod.POST)
@Api(tags = "应用管理")
public class XiotSystemAppController extends SystemBaseController {
    @Autowired // NOSONAR
    private XiotSystemAppService applicationService;

    @RequestMapping(value="/list",method=RequestMethod.GET)
    @Log("获取应用列表分页")
    @ApiOperation("获取应用列表分页")
    public R<Page<XiotSystemAppVo>> appList(@RequestParam(value = "current", defaultValue = "0")Long current,
                                            @RequestParam(value = "size", defaultValue = "10")Long size,
                                            @RequestParam(value = "keyword",required = false)String keyword){
        Page checkPage = checkPage(current,size);
        Page page= applicationService.getVoPage(checkPage.getCurrent(),checkPage.getSize(),keyword);
        return successRWithData(page);

    }

    @RequestMapping(value="/listNew",method=RequestMethod.POST)
    @Log("获取应用列表下拉")
    @ApiOperation("获取应用列表下拉")
    public R<List<XiotSystemAppVo>> appListNew(){
        List list= applicationService.getList();
        return successRWithData(list);
    }

    @RequestMapping(value="/add",method= RequestMethod.POST)
    @Log("添加应用")
    @ApiOperation("添加应用")
    public R<XiotSystemAppVo> add(@Validated @RequestBody XiotSystemAppVo vo){
        vo.setCreateBy(BizContext.getUserId());
        XiotSystemAppVo systemApplicationVo= applicationService.addApp(vo);
        return successRWithData(systemApplicationVo);
    }

    /**
     * 创建mqtt的User。因为怕创建账号必须要先于创建mqttUser。但是mqtt创建会报错。
     * 报错了去删账号也不合适。因为不是必须关系。所以单独个给接口，让能够再出错的时候再有办法能够添加账号
     * @param id
     * @return
     */
    @RequestMapping(value="/addMqttUser",method=RequestMethod.POST)
    @Log("添加Mqtt用户")
    @ApiOperation("添加Mqtt用户")
    public R<XiotSystemAppVo> addMqttUser(@RequestParam("id")Long id){
        XiotSystemAppVo adminApplicationVo= applicationService.addMqttUserForApp(id);
        return successRWithData(adminApplicationVo);
    }

    @RequestMapping(value="/update",method=RequestMethod.POST)
    @Log("更新应用")
    @ApiOperation("更新应用")
    public R<XiotSystemAppVo> update(@Validated @RequestBody XiotSystemAppVo vo){
        XiotSystemAppVo applicationVo= applicationService.updateApp(vo);
        return successRWithData(applicationVo);
    }


    @RequestMapping(value="/delete",method=RequestMethod.POST)
    @Log("删除应用")
    @ApiOperation("删除应用")
    public R<String> delete(@RequestParam("id")Long id){
        applicationService.deleteApp(id);
        return successRWithData("删除成功");
    }

    @RequestMapping(value="/updatecode",method=RequestMethod.POST)
    @Log("更新应用code")
    @ApiOperation("更新应用code")
    public R<String> updatecode(@RequestParam("id")Long id){
        applicationService.updateCode(id);
        return successRWithData("更新成功");
    }

}
