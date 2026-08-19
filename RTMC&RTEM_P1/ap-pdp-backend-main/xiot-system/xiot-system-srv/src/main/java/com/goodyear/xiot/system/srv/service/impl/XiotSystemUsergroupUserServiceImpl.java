package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.api.model.vo.XiotSystemUserVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemUser;
import com.goodyear.xiot.system.srv.entity.XiotSystemUsergroupUser;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemUsergroupUserMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemUserService;
import com.goodyear.xiot.system.srv.service.XiotSystemUsergroupUserService;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Service
public class XiotSystemUsergroupUserServiceImpl extends ServiceImpl<XiotSystemUsergroupUserMapper, XiotSystemUsergroupUser> implements XiotSystemUsergroupUserService {

    @Autowired // NOSONAR
    private XiotSystemUserService userService;

    @Override
    public List getListByGroupId(Long groupId) {
        QueryWrapper<XiotSystemUsergroupUser> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemUsergroupUser::getGroupId,groupId);
        return this.list(queryWrapper);

    }

    @Override
    public Page<XiotSystemUserVo> getPage(Long current, Long size, Long groupId, String keyword) {
        QueryWrapper<XiotSystemUsergroupUser> queryWrapper=new QueryWrapper();
        queryWrapper.lambda().eq(XiotSystemUsergroupUser::getGroupId,groupId);
        List<XiotSystemUsergroupUser> userList= this.list(queryWrapper);
        List<Long> userIdList=new ArrayList<>();
        for (XiotSystemUsergroupUser device:userList){
            userIdList.add(device.getUserId());
        }
        if (userIdList.size()==0){
            return new Page<>();
        }
        Page param= SystemBaseController.checkPage(current,size);
        QueryWrapper<XiotSystemUser> userQueryWrapper=new QueryWrapper<>();
        userQueryWrapper.lambda().in(XiotSystemUser::getUserId,userIdList);
        if (keyword!=null){
            userQueryWrapper.lambda().like(XiotSystemUser::getUsername,keyword);
        }
        return userService.getUserPage(param,userQueryWrapper);

    }

    @Override
    public int removeUserFromGroup(Long groupId, ArrayList<Long> userIds) {
        QueryWrapper<XiotSystemUsergroupUser> queryWrapper=new QueryWrapper();
        queryWrapper.lambda().eq(XiotSystemUsergroupUser::getGroupId,groupId);
        queryWrapper.lambda().in(XiotSystemUsergroupUser::getUserId,userIds);
        this.remove(queryWrapper);
        return 1;
    }

    @Override
    public int insertUser2Group(Long groupId, ArrayList<Long> userIds) {
        QueryWrapper<XiotSystemUsergroupUser> queryWrapper=new QueryWrapper();
        queryWrapper.lambda().eq(XiotSystemUsergroupUser::getGroupId,groupId);
        queryWrapper.lambda().in(XiotSystemUsergroupUser::getUserId,userIds);
        List<XiotSystemUsergroupUser> existList= this.list(queryWrapper);
        for (XiotSystemUsergroupUser device:existList){
            userIds.remove(device.getUserId());
        }
        List<XiotSystemUsergroupUser> objList=new ArrayList<>();
        for (Long userId:userIds){
            XiotSystemUsergroupUser tagDevice=new XiotSystemUsergroupUser();
            tagDevice.setGroupId(groupId);
            tagDevice.setUserId(userId);
            objList.add(tagDevice);
        }
        if (objList.size()>0){
            this.saveBatch(objList);
        }
        return 1;
    }

    @Override
    public List<XiotSystemUsergroupUser> getList(Long groupId, ArrayList<Long> userIds) {
        if(userIds!=null){
            QueryWrapper<XiotSystemUsergroupUser> queryWrapper=new QueryWrapper();
            queryWrapper.lambda().eq(XiotSystemUsergroupUser::getGroupId,groupId);
            queryWrapper.lambda().in(XiotSystemUsergroupUser::getUserId,userIds);
            List<XiotSystemUsergroupUser> existList= this.list(queryWrapper);
            return existList;
        }else{
            return null;
        }
    }
}
