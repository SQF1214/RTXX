package com.goodyear.xiot.system.srv.web.frontend.subscribe.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeDeviceService;
import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdTypeVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdVo;
import com.goodyear.xiot.device.api.service.IDevRcpApi;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemSubscribeDeviceVo;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemSubscribeRequestVo;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemSubscribeVo;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeDeviceService;
import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeService;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author goodyear
 * @since 2020-08-24
 */
@Slf4j
@RestController
@RequestMapping(value="/system/subscribe",method=RequestMethod.POST)
@Api(tags = "订阅相关")
public class XiotSystemSubscribeController extends SystemBaseController {

    @Autowired // NOSONAR
    private XiotSystemSubscribeService subscribeService;

    @Autowired // NOSONAR
    private IDevRcpApi devRcpApi;

    @RequestMapping(value="/list",method=RequestMethod.POST)
    @Log("获取订阅列表")
    @ApiOperation("获取订阅列表")
    public R<Page<XiotSystemSubscribeVo>> appList(@RequestParam(value = "current", defaultValue = "0")Long current,
                                                  @RequestParam(value = "size", defaultValue = "10")Long size, @RequestBody XiotSystemSubscribeRequestVo vo){
        Page checkPage = checkPage(current,size);
        Page page= subscribeService.getVoPage(checkPage.getCurrent(),checkPage.getSize(),vo);
        return successRWithData(page);

    }

    @RequestMapping(value="/add",method=RequestMethod.POST)
    @Log("添加订阅")
    @ApiOperation("添加订阅")
    public R<XiotSystemSubscribeVo> add(@Validated @RequestBody XiotSystemSubscribeVo input){
        input.setUserId(BizContext.getUserId());
        XiotSystemSubscribeVo result= subscribeService.addSubscribe(input);
        return successRWithData(result);
    }

    @RequestMapping(value="/update",method=RequestMethod.POST)
    @Log("更新订阅")
    @ApiOperation("更新订阅")
    public R<XiotSystemSubscribeVo> update(@Validated @RequestBody XiotSystemSubscribeVo input){
        input.setUserId(BizContext.getUserId());
        XiotSystemSubscribeVo result= subscribeService.updateSubscribe(input);
        return successRWithData(result);
    }


    @RequestMapping(value="/delete",method=RequestMethod.POST)
    @Log("删除订阅")
    @ApiOperation("删除订阅")
    public R<String> delete(@RequestParam("id")Long id){
        subscribeService.deleteSubscribe(id);
        return successRWithData("删除成功");

    }

    /**
     * 激活或者警用
     * @param id
     * @return
     */
    @RequestMapping(value="/changestate",method= RequestMethod.POST)
    public R<XiotSystemSubscribeVo> enable(@RequestParam("id")Long id){
        subscribeService.changeState(id);
        return successRWithData("操作成功");
    }



    @Autowired // NOSONAR
    private XiotSystemSubscribeDeviceService subscribeDeviceService;

    @RequestMapping(value="/device/list",method=RequestMethod.POST)
    public R<Page<XiotSystemSubscribeDeviceVo>> list(@RequestParam(value = "current", defaultValue = "0")Long current,
                                                     @RequestParam(value = "size", defaultValue = "10")Long size,
                                                     @RequestParam(value = "subscribeId")Long subscribeId){
        Page checkPage = checkPage(current,size);
        Page<XiotSystemSubscribeDeviceVo> voPage=subscribeDeviceService.getVoPage(checkPage.getCurrent(),checkPage.getSize(),subscribeId);
        return successRWithData(voPage);

    }



    @RequestMapping(value="/device/add",method=RequestMethod.POST)
    public R add(@RequestParam(value = "subscribeId")Long subscribeId, @RequestParam("devIds") List<Long> devIds){

        subscribeDeviceService.addDevice(subscribeId,devIds);
        return successRWithData("添加成功");

    }

    @RequestMapping(value="/device/update",method=RequestMethod.POST)
    public R update(@RequestParam(value = "subscribeId")Long subscribeId, @RequestParam("devIds")List<Long> devIds){

        subscribeDeviceService.updateDevice(subscribeId,devIds);
        return successRWithData("更新成功");

    }


    @RequestMapping(value="/device/delete",method=RequestMethod.POST)
    public R delete(@RequestParam(value = "subscribeId")Long subscribeId, @RequestParam("devIds")List<Long> devIds){

        subscribeDeviceService.deleteDevice(subscribeId,devIds);
        return successRWithData("删除成功");

    }



    /**
     * /product/type/listNew 获取产品类型
     */
    @RequestMapping(value = "/getProdTypeList", method = RequestMethod.GET)
    @Log("获取产品类型")
    @ApiOperation("获取产品类型")
    public R<List<XiotDevProdTypeVo>> getProdTypeList() {
        R<List<XiotDevProdTypeVo>> voR = new R<>();
        try {
            List <XiotDevProdTypeVo> vos  = devRcpApi.listProdType().getData();
            voR.setCode(R.SUCCESS);
            voR.setData(vos);
        }catch (Exception e){
            log.error(e.toString());

            voR.setCode(R.FAIL);
        }
        return voR;
    }


    /**
     * 根据产品类型id 获取产品列表信息 device服务：/getByProdTypeId
     */
    @ApiOperation("根据产品类型id 获取产品列表信息")
    @RequestMapping(value = "/getProdByTypeId", method = RequestMethod.GET)
    R<List<XiotDevProdVo>> getProdByTypeId(@RequestParam Long prodTypeId){
        R <List<XiotDevProdVo>> r = devRcpApi.getByProdTypeId(prodTypeId);
        return r;
    }


    /**
     * 根据用户id和产品id获取设备分页列表
     */
    @ApiOperation("根据用户id和产品id获取设备分页列表")
    @RequestMapping(value = "/getDevPage", method = RequestMethod.POST)
    public R<Page<XiotDevDeviceDto>> getDevPage(@RequestParam(value = "current", defaultValue = "0")Long current,
                                                @RequestParam(value = "size", defaultValue = "10")Long size,
                                                @Validated @RequestBody XiotDevDeviceDto xiotDevDeviceDto){
        return devRcpApi.listDev(current,size,xiotDevDeviceDto.getProdId());
    }
}
