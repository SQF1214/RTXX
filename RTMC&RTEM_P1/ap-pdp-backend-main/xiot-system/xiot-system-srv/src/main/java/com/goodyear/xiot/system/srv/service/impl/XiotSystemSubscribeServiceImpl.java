package com.goodyear.xiot.system.srv.service.impl;


import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.*;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemSubscribeRequestVo;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemSubscribeVo;
import com.goodyear.xiot.system.srv.entity.emq.MqttAcl;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemSubscribeMapper;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemAppAccount;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemSubscribe;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.notice.SubscribeObsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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
public class XiotSystemSubscribeServiceImpl extends ServiceImpl<XiotSystemSubscribeMapper, XiotSystemSubscribe> implements XiotSystemSubscribeService {

    @Autowired // NOSONAR
    private XiotSystemAppService appService;
    @Autowired // NOSONAR
    private XiotSystemSubscribeDeviceService subscribeDeviceService;
    @Autowired // NOSONAR
    private XiotSystemAppAccountService appAccountService;
    @Autowired // NOSONAR
    private SubscribeObsService obsService;

    @Autowired // NOSONAR
    private MqttAclService aclService;


    @Override
    public List getListByAppId(Long appId) {
        QueryWrapper<XiotSystemSubscribe> queryWrapper=new QueryWrapper();
        queryWrapper.lambda().eq(XiotSystemSubscribe::getAppId,appId);
        return  this.list(queryWrapper);

    }

    @Override
    public Page getVoPage(Long current, Long size, XiotSystemSubscribeRequestVo requestVo) {
        //条件
        QueryWrapper<XiotSystemSubscribe> queryWrapper=new QueryWrapper();
        if (requestVo!=null){
            if (requestVo.getKeyword()!=null){
                String keyword=requestVo.getKeyword();
                queryWrapper.lambda().or().like(XiotSystemSubscribe::getRemark,keyword);
                queryWrapper.lambda().or().like(XiotSystemSubscribe::getName,keyword);
            }
            if (requestVo.getAppId()!=null){
                queryWrapper.lambda().eq(XiotSystemSubscribe::getAppId,requestVo.getAppId());
            }
        }
        if(BizContext.getRoleList().contains("user")){
            queryWrapper.lambda().eq(XiotSystemSubscribe::getUserId,BizContext.getUserId());
        }
        Page param= SystemBaseController.checkPage(current,size);
        //查询
        Page<XiotSystemSubscribe> applicationPage=this.page(param,queryWrapper);

        //转换
        Page <XiotSystemSubscribeVo> voPage=new Page<>();
        BeanCopyUtil.copyProperties(applicationPage,voPage);
        List<XiotSystemSubscribeVo> voList= BeanCopyUtil.copyListProperties(applicationPage.getRecords(), XiotSystemSubscribeVo::new);
        //补全信息
        for (XiotSystemSubscribeVo vo:voList){
            vo.setAppName(appService.getNameById(vo.getAppId()));
        }
        List<XiotSystemSubscribeVo> errorData=voList.stream().filter(vo->vo.getAppName()==null).collect(Collectors.toList());
        if (errorData.size()>0) {
            log.error("数据订阅垃圾数据:" + errorData);
            for (XiotSystemSubscribeVo errorVo:errorData){
                this.forceDeleteSub(errorVo.getId());
            }

            voList.removeAll(errorData);
        }

        voPage.setRecords(voList);
        return voPage;

    }

    @Override
    public void deleteSubscribe(Long id) {
        canDelete(id);
        XiotSystemSubscribe subscribe=this.getById(id);
        if (subscribe!=null){
           // removeMqtt(subscribe);
            this.removeById(id);
        }
    }

    private void forceDeleteSub(Long id){
        this.removeById(id);
        subscribeDeviceService.deleteDevice(id,null);
    }

    @Override
    public XiotSystemSubscribeVo addSubscribe(XiotSystemSubscribeVo input) {
        canAdd(input);
        XiotSystemSubscribe subscribe=new XiotSystemSubscribe();
        BeanCopyUtil.copyProperties(input,subscribe);

        this.save(subscribe);
        BeanCopyUtil.copyProperties(subscribe,input);
        input.setAppName(appService.getNameById(subscribe.getAppId()));


        return input;
    }



    @Override
    public XiotSystemSubscribeVo updateSubscribe(XiotSystemSubscribeVo input) {
        canUpdate(input);

        XiotSystemSubscribe subscribe=new XiotSystemSubscribe();
        BeanCopyUtil.copyProperties(input,subscribe);
        this.updateById(subscribe);
        BeanCopyUtil.copyProperties(subscribe,input);
        input.setAppName(appService.getNameById(subscribe.getAppId()));

        return input;

    }

    private void canAdd(XiotSystemSubscribeVo input) {
        QueryWrapper<XiotSystemSubscribe> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemSubscribe::getName,input.getName());
        List result=this.list(queryWrapper);
        if (result.size()>0){
            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_NAME_DUP);
        }
        //现在只有mqtt。所以没判断平台。后期有多平台的话。要修改这里，获取指定平台账号
       List accountList= appAccountService.getAccountListByAppInfo(input.getAppId());
        if (accountList.size()==0){
            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_NOT_MQTT_ACCOUNT);
        }


    }

    private void canUpdate(XiotSystemSubscribeVo input) {
        QueryWrapper<XiotSystemSubscribe> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemSubscribe::getName,input.getName());
        queryWrapper.lambda().ne(XiotSystemSubscribe::getId,input.getId());
        List result=this.list(queryWrapper);
        if (result.size()>0){
            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_NAME_DUP);
        }
    }

    private void canDelete(Long subscribeId){
        List deviceList= subscribeDeviceService.getListBySubscribeId(subscribeId);
        if (deviceList.size()>0){
            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_HAVE_DEVICE);
        }
        XiotSystemSubscribe subscribe=this.getById(subscribeId);
        if (subscribe==null){
            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_NOT_EXISTS);
        }
        if (subscribe.getState()==1){
            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_IS_ACTIVE);
        }

    }

    @Override
    public List<XiotSystemSubscribe> allActiveSubscribes() {
        QueryWrapper<XiotSystemSubscribe> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemSubscribe::getState,1);
        return this.list(queryWrapper);
    }


    @Override
    public void changeState(Long id) {
        XiotSystemSubscribe subscribe=this.getById(id);
        if (subscribe==null){
            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_NOT_EXISTS);
        }

        Integer target=0;
        if (subscribe.getState()==0){
            target=1;
        }
        subscribe.setState(target);
        //激活。添加topic
        if (target==1){
            //topic
            String topic= SecureUtil.sha256(subscribe.getName());
            subscribe.setTopic(topic);
            addInfoToMqtt(subscribe);
            obsService.updateSubscribe(subscribe);
            //通过订阅拿应用id 再用应用id 获取account  一个应用只有一个mqtt账户 不知道为什么以前要设计成集合
            String account = getMqttAccount(subscribe.getAppId());
                //添加mqtt_acl权限
                MqttAcl acl = new MqttAcl();
                //1: subscribe, 2: publish, 3: pubsub
                acl.setAccess(2);
                //0: deny, 1: allow
                acl.setAllow(0);
                acl.setUsername(account);
                acl.setClientid(account);
                acl.setTopic(subscribe.getTopic());
                aclService.addAcl(acl);

        }else{
            //清除mqtt
            cleanMqtt(subscribe);
        }
        //更新
        this.updateById(subscribe);
    }

    private void addInfoToMqtt(XiotSystemSubscribe input) {
        //topic创建后就不删除了。禁用也就是从内存中移除。因为启动的时候读取的是激活的。也不存在误发问题
        if (input.getTopic()!=null){
            //添加到缓存中就行
            obsService.addSubscribe(input);
        }

    }

    private void cleanMqtt(XiotSystemSubscribe subscribe) {
        //缓存中移除就行
        obsService.disableSubscribe(subscribe);
    }


    private void removeMqtt(XiotSystemSubscribe subscribe) {
        //删除订阅的时候删除topic权限。因为没必要留着了。。
        String account=getMqttAccount(subscribe.getAppId());
        if (account==null){
            log.error("订阅无法获取到mqtt账号:"+subscribe);
            return;//因为其实不删除也就是rabbitmq里看着比较乱。影响是没有的。因为没人能往那个topic里发消息。除了System。。
        }
    }

    private String getMqttAccount(Long appId){
        List<XiotSystemAppAccount> accountList= appAccountService.getAccountListByAppInfo(appId);
        for (XiotSystemAppAccount account:accountList){
            if (account.getPlatform().equals("mqtt")){
                return account.getAccount();
            }
        }

        return null;
    }
}
