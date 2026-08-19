package com.goodyear.xiot.system.srv.service.impl;

import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.*;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.base.utils.NumberUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemAppAccountVo;
import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemAppVo;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemApplicationMapper;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemApp;
import com.goodyear.xiot.system.srv.web.frontend.subscribe.entity.XiotSystemAppAccount;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author goodyear
 * @since 2020-08-24
 */
@Service
public class XiotSystemAppServiceImpl extends ServiceImpl<XiotSystemApplicationMapper, XiotSystemApp> implements XiotSystemAppService {

    @Autowired // NOSONAR
    private XiotSystemUserService userService;
    @Autowired // NOSONAR
    private XiotSystemSubscribeService subscribeService;

    private List<XiotSystemApp> cacheAppList;

    @Autowired // NOSONAR
    private XiotSystemAppAccountService appAccountsService;

    @Autowired // NOSONAR
    private MqttUserService mqttUserService;

    @Override
    public Page<XiotSystemAppVo> getVoPage(Long current, Long size, String keyword) {
        //条件
        QueryWrapper<XiotSystemApp> queryWrapper=new QueryWrapper();
        //租户管理员查租户下所有用户 普通租户查当前登录用户
        if(BizContext.getRoleList().contains("user")){
            queryWrapper.lambda().eq(XiotSystemApp::getCreateBy,BizContext.getUserId());
        }
        if (keyword!=null){
            queryWrapper.lambda().and(wrapper ->wrapper.like(XiotSystemApp::getName,keyword).or().like(XiotSystemApp::getRemark,keyword));
        }
        Page param= SystemBaseController.checkPage(current,size);
        //查询
        Page<XiotSystemApp> applicationPage=this.page(param,queryWrapper);

        //转换
        Page <XiotSystemAppVo> voPage=new Page<>();
        BeanCopyUtil.copyProperties(applicationPage,voPage);
        List<XiotSystemAppVo> voList= BeanCopyUtil.copyListProperties(applicationPage.getRecords(), XiotSystemAppVo::new);
        voPage.setRecords(voList);
        //补全信息
        for (XiotSystemAppVo vo:voList){
            vo.setCreateName(userService.getNameById(vo.getCreateBy()));
            vo.setAccountList(getAccountsForApp(vo));
        }

        return voPage;
    }

    @Override
    @Transactional(rollbackFor = { Exception.class })
    public XiotSystemAppVo addApp(XiotSystemAppVo vo) {
        appCanAdd(vo);
        XiotSystemApp application=new XiotSystemApp();
        BeanCopyUtil.copyProperties(vo,application);
        //生成code和key
        createKeyAndCodeForApp(application);
        this.save(application);
        //创建账号
        addMqttUserForApp(application.getId());

        BeanCopyUtil.copyProperties(application,vo);
        fillVo(vo);
        return vo;
    }


    @Override
    public synchronized XiotSystemAppVo addMqttUserForApp(Long id) {
        //判断应用存在
        XiotSystemApp application=this.getById(id);
        if (application==null){
            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_APP_NOT_EXISTS);
        }
        //判断账号存在
       int size= appAccountsService.getAccountListByAppInfo(id).size();
        if (size>0){
            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_APP_MQTT_EXISTS);
        }
        //创建账号
//        try {
        createAccountForApp(application);
//        } catch (Exception e) {
//            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_APP_MQTT_ERROR);
//        }
        XiotSystemAppVo vo=new XiotSystemAppVo();
        BeanCopyUtil.copyProperties(application,vo);
        fillVo(vo);
        return vo;
    }

    @Override
    public void updateCode(Long id) {
        XiotSystemApp app=this.getById(id);
        if (app==null){
            throw new BusinessException(SystemErrorCodeEnum.SYS_DB_NOTEXIT);
        }
        app.setCode(SecureUtil.sha256(NumberUtil.RandomUtil(8)));
        this.updateById(app);
    }

    @Override
    public List<XiotSystemAppVo> getList() {
        //条件
        QueryWrapper<XiotSystemApp> queryWrapper=new QueryWrapper();
        //普通租户只查当前登录用户 租户管理员查租户下全部
        if(BizContext.getRoleList().contains("user")) {
            queryWrapper.lambda().eq(XiotSystemApp::getCreateBy, BizContext.getUserId());
        }
        //查询
        List<XiotSystemApp> applicationList=this.list(queryWrapper);

        //转换
        List <XiotSystemAppVo> voList=new ArrayList<>();
        BeanCopyUtil.copyProperties(applicationList,voList);
        List<XiotSystemAppVo> list= BeanCopyUtil.copyListProperties(applicationList, XiotSystemAppVo::new);
        return list;
    }


    @Override
    public XiotSystemAppVo updateApp(XiotSystemAppVo vo) {
        appCanUpdate(vo);
        XiotSystemApp application=new XiotSystemApp();
        BeanCopyUtil.copyProperties(vo,application);
        this.updateById(application);
        BeanCopyUtil.copyProperties(application,vo);
        this.fillVo(vo);

        return vo;
    }

    @Override
    public void deleteApp(Long id) {
        appCanDelete(id);
        cacheAppList=new ArrayList<>();
        appAccountsService.removeAccountByAppId(id);
        this.removeById(id);

    }



    @Override
    public String getNameById(Long appId) {
        QueryWrapper<XiotSystemApp> queryWrapper=new QueryWrapper();
        queryWrapper.lambda().eq(XiotSystemApp::getId,appId);
         XiotSystemApp app=this.getOne(queryWrapper,false);
         if (app==null){
           return null;
         }
         return app.getName();
    }

    @Override
    public boolean appValid(String appKey, String appCode) {
        if (cacheAppList==null){
            cacheAppList=new ArrayList<>();
        }
        for (XiotSystemApp cacheApp:cacheAppList){
            if (cacheApp.getKey().equals(appKey) && cacheApp.getCode().equals(appCode)){
                return true;
            }
        }

        QueryWrapper<XiotSystemApp> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemApp::getKey,appKey);
        queryWrapper.lambda().eq(XiotSystemApp::getCode,appCode);
        XiotSystemApp app=this.getOne(queryWrapper,false);
        if (app!=null){
           cacheAppList.add(app);
            return true;
        }

        return false;
    }


    private void appCanDelete(Long id) {
          List subscribeList=subscribeService.getListByAppId(id);
          if (subscribeList.size()>0){
              throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_APP_NOT_EMPTY);
          }
    }


    private void  appCanAdd(XiotSystemAppVo vo){
        String name= vo.getName();
        QueryWrapper<XiotSystemApp> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemApp::getName,name);
        queryWrapper.lambda().eq(XiotSystemApp::getCreateBy,vo.getCreateBy());
        int size=this.list(queryWrapper).size();
        if (size>=1){
            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_APP_NAME_DUP);
        }



    }

    private void appCanUpdate(XiotSystemAppVo vo){
        String name= vo.getName();
        QueryWrapper<XiotSystemApp> queryWrapper=new QueryWrapper<>();
        //除了它还叫它的
        queryWrapper.lambda().eq(XiotSystemApp::getName,name);
        queryWrapper.lambda().ne(XiotSystemApp::getId,vo.getId());
        int size=this.list(queryWrapper).size();
        if (size>=1){
            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_APP_NAME_DUP);
        }
    }

    private void createKeyAndCodeForApp(XiotSystemApp application){
        String code= SecureUtil.sha256(NumberUtil.RandomUtil(8));
        String key= SecureUtil.sha256(NumberUtil.RandomUtil(8));
        application.setCode(code);
        application.setKey(key);
    }

    private XiotSystemAppAccountVo createAccountForApp(XiotSystemApp application) {
        String account= application.getName();//保证唯一对应关系。方便查找
        String password=SecureUtil.sha256(application.getName());
        //mqtt创建账号
        boolean result= mqttUserService.createAccount(account,password);
        if (result==false){
            throw new BusinessException(SystemErrorCodeEnum.SUBSCRIBE_APP_MQTT_ERROR);
        }
        //创建失败的话就不用添加账号了。。
        XiotSystemAppAccount entity=new XiotSystemAppAccount();
        entity.setAppId(application.getId());
        entity.setPlatform("mqtt");
        entity.setMqttAccountInfo(account,password);
        appAccountsService.save(entity);
        XiotSystemAppAccountVo vo=new XiotSystemAppAccountVo();
        BeanCopyUtil.copyProperties(entity,vo);
        return vo;

    }


    private void fillVo(XiotSystemAppVo vo){
        vo.setCreateName(userService.getNameById(vo.getCreateBy()));
    }

    private List<XiotSystemAppAccountVo> getAccountsForApp(XiotSystemAppVo vo) {

        QueryWrapper<XiotSystemAppAccount> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemAppAccount::getAppId,vo.getId());
        List<XiotSystemAppAccount> accountsList= appAccountsService.list(queryWrapper);
        List<XiotSystemAppAccountVo> voList= BeanCopyUtil.copyListProperties(accountsList,XiotSystemAppAccountVo::new);
        return voList;
    }



    public static String strTo16(String s) {
        String str = "";
        for (int i = 0; i < s.length(); i++) {
            int ch = (int) s.charAt(i);
            String s4 = Integer.toHexString(ch);
            str = str + s4;
        }
        return str;
    }
}
