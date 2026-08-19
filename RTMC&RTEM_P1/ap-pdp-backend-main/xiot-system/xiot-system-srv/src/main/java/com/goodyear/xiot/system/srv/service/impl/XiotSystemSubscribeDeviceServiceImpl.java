package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeDeviceService;
import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.service.IDevRcpApi;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemSubscribeDeviceVo;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemSubscribeDeviceMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeDeviceService;
import com.goodyear.xiot.system.srv.service.XiotSystemSubscribeService;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemSubscribe;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemSubscribeDevice;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.notice.SubscribeObsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author goodyear
 * @since 2020-08-24
 */
@Service
@Slf4j
public class XiotSystemSubscribeDeviceServiceImpl extends ServiceImpl<XiotSystemSubscribeDeviceMapper, XiotSystemSubscribeDevice> implements XiotSystemSubscribeDeviceService {

    @Autowired // NOSONAR
    private IDevRcpApi devRcpApi;
    @Autowired // NOSONAR
    private SubscribeObsService obsService;

    @Autowired // NOSONAR
    private XiotSystemSubscribeService subscribeService;

    @Override
    public void removeBySubscribeId(Long id) {
        log.info("移除订阅设备By订阅Id:"+id);
        XiotSystemSubscribe subscribe=subscribeService.getById(id);
        //监听处理
        obsService.disableSubscribe(subscribe);

        QueryWrapper<XiotSystemSubscribeDevice> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemSubscribeDevice::getSubscribeId,id);
        this.remove(queryWrapper);
    }

    @Override
    public Page<XiotSystemSubscribeDeviceVo> getVoPage(Long current, Long size, Long subscribeId) {
        QueryWrapper<XiotSystemSubscribeDevice> queryWrapper=new QueryWrapper();
        queryWrapper.lambda().eq(XiotSystemSubscribeDevice::getSubscribeId,subscribeId);
        Page param= SystemBaseController.checkPage(current,size);

        Page<XiotSystemSubscribeDevice> page=this.page(param,queryWrapper);
        log.info("获取订阅设备成功"+page);
        Page<XiotSystemSubscribeDeviceVo> voPage=new Page<>();
        BeanCopyUtil.copyProperties(page,voPage);

        List<XiotSystemSubscribeDeviceVo> voList= BeanCopyUtil.copyListProperties(page.getRecords(),XiotSystemSubscribeDeviceVo::new);

        for (XiotSystemSubscribeDeviceVo vo:voList){
            R<XiotDevDeviceDto> devDeviceDtoR=devRcpApi.getDevById(Long.valueOf(vo.getDevId())); // NOSONAR

            if (devDeviceDtoR!=null &&  devDeviceDtoR.getData()!=null){
                vo.setDevName(devDeviceDtoR.getData().getDevName());
            }else{
                List<Long> devIdList=new ArrayList<>();
                devIdList.add(vo.getDevId());
                deleteDevice(subscribeId,devIdList);
                log.error("获取设备为空:"+vo.getDevId());
            }
        }
        //骚不骚？
        voList= voList.stream().filter(vo->vo.getDevName()!=null).collect(Collectors.toList());
        voPage.setRecords(voList);
        return voPage;

    }

    @Override
    @Transactional
    public void updateDevice(Long subscribeId, List<Long> devIds) {
        QueryWrapper<XiotSystemSubscribeDevice> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemSubscribeDevice::getSubscribeId,subscribeId);
        this.remove(queryWrapper);

        List<XiotSystemSubscribeDevice> addList=new ArrayList<>();
        for (Long devId:devIds){
            XiotSystemSubscribeDevice subscribeDevice=new XiotSystemSubscribeDevice();
            subscribeDevice.setDevId(devId);
            subscribeDevice.setSubscribeId(subscribeId);
            addList.add(subscribeDevice);
        }

        if (addList.size()>0){
            this.saveBatch(addList);
            obsService.updateSubscribe(subscribeService.getById(subscribeId));
        }

    }

    @Override
    @Transactional
    public void addDevice(Long subscribeId, List<Long> devIds) {

        List<XiotSystemSubscribeDevice> addList=new ArrayList<>();
        //去除存在的
        List<XiotSystemSubscribeDevice> existList=listBySubscribeId(subscribeId,devIds);
        for (XiotSystemSubscribeDevice subscribeDevice:existList){
            devIds.remove(subscribeDevice.getDevId());
        }

        for (Long devId:devIds){
            XiotSystemSubscribeDevice subscribeDevice=new XiotSystemSubscribeDevice();
            subscribeDevice.setDevId(devId);
            subscribeDevice.setSubscribeId(subscribeId);
            addList.add(subscribeDevice);
        }

        if (addList.size()>0){
            this.saveBatch(addList);
            obsService.updateSubscribe(subscribeService.getById(subscribeId));
        }
    }

    @Override
    public void deleteDevice(Long subscribeId, List<Long> devIds) {
        QueryWrapper<XiotSystemSubscribeDevice> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemSubscribeDevice::getSubscribeId,subscribeId);
        if (devIds!=null && devIds.size()>0) {
            queryWrapper.lambda().in(XiotSystemSubscribeDevice::getDevId, devIds);
        }
        this.remove(queryWrapper);
        obsService.updateSubscribe(subscribeService.getById(subscribeId));

    }

    @Override
    public List<XiotSystemSubscribeDevice> getListBySubscribeId(Long id) {
        QueryWrapper<XiotSystemSubscribeDevice> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemSubscribeDevice::getSubscribeId,id);
        return this.list(queryWrapper);

    }

    @Override
    public List<Long> getAllDeviceIdList() {
        List<Long> idList=new ArrayList<>();
        List<XiotSystemSubscribeDevice>  deviceList= this.list();
        for (XiotSystemSubscribeDevice device:deviceList){
            idList.add(device.getDevId());
        }
        return idList;
    }


    public List<XiotSystemSubscribeDevice> listBySubscribeId(Long subscribeId,List<Long> devIds){
        QueryWrapper<XiotSystemSubscribeDevice> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemSubscribeDevice::getSubscribeId,subscribeId);
        queryWrapper.lambda().in(XiotSystemSubscribeDevice::getDevId,devIds);
        return this.list(queryWrapper);


    }
}
