package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.XiotSystemUsergroupVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemUsergroup;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemUsergroupMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemUserService;
import com.goodyear.xiot.system.srv.service.XiotSystemUsergroupService;
import com.goodyear.xiot.system.srv.service.XiotSystemUsergroupUserService;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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
public class XiotSystemUsergroupServiceImpl extends ServiceImpl<XiotSystemUsergroupMapper, XiotSystemUsergroup> implements XiotSystemUsergroupService {

    @Autowired // NOSONAR
    private XiotSystemUserService userService;
    @Autowired // NOSONAR
    private XiotSystemUsergroupUserService usergroupUserService;
//    @Autowired // NOSONAR
//    private XiotSystemUsergroupDeviceService usergroupDeviceService;

    @Override
    public Page<XiotSystemUsergroupVo> getPage(Long current, Long size, Long userId, String keyword) {
        Page param= SystemBaseController.checkPage(current,size);
        QueryWrapper<XiotSystemUsergroup> queryWrapper=new QueryWrapper<>();
        if (userId!=null){
            queryWrapper.lambda().eq(XiotSystemUsergroup::getCreateBy,userId);
        }
        if (keyword!=null){
            queryWrapper.lambda().and(wrapper ->wrapper.like(XiotSystemUsergroup::getName,keyword).or().like(XiotSystemUsergroup::getRemark,keyword));
        }
        queryWrapper.lambda().orderByDesc(XiotSystemUsergroup::getCreateTime);

        Page<XiotSystemUsergroup> page=this.page(param,queryWrapper);
        Page<XiotSystemUsergroupVo> voPage=SystemBaseController.copyPage(page,XiotSystemUsergroupVo::new);
        for (XiotSystemUsergroupVo vo:voPage.getRecords()){
            vo.setCreateName(userService.getNameById(vo.getCreateBy()));
        }
        return voPage;
    }

    @Override
    public XiotSystemUsergroupVo addGroup(XiotSystemUsergroupVo input) {
        this.canAdd(input);
        XiotSystemUsergroup entity=new XiotSystemUsergroup();
        BeanCopyUtil.copyProperties(input,entity);
        this.save(entity);
        BeanCopyUtil.copyProperties(entity,input);
        input.setCreateName(userService.getNameById(entity.getCreateBy()));

        return input;
    }

    @Override
    public XiotSystemUsergroupVo updateGroup(XiotSystemUsergroupVo input) {
        this.canUpdate(input);
        XiotSystemUsergroup entity=new XiotSystemUsergroup();
        BeanCopyUtil.copyProperties(input,entity);
        this.updateById(entity);
        BeanCopyUtil.copyProperties(entity,input);
        input.setCreateName(userService.getNameById(entity.getCreateBy()));
        return input;
    }

    @Override
    public void deleteGroup(Long input) {
        this.canDelete(input);
        this.removeById(input);
    }


    private void  canAdd(XiotSystemUsergroupVo input){
        QueryWrapper<XiotSystemUsergroup> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemUsergroup::getName,input.getName());
        int size= this.list(queryWrapper).size();
        if (size>0){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_USERGROUP_DUP_NAME);
        }
    }

    private void  canUpdate(XiotSystemUsergroupVo input){
        QueryWrapper<XiotSystemUsergroup> queryWrapper=new QueryWrapper<>();
        queryWrapper.lambda().eq(XiotSystemUsergroup::getName,input.getName());
        queryWrapper.lambda().ne(XiotSystemUsergroup::getId,input.getId());
        int size= this.list(queryWrapper).size();
        if (size>0){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_USERGROUP_DUP_NAME);
        }
    }

    public void canDelete(Long id){
        List result=  usergroupUserService.getListByGroupId(id);
        if(result.size()>0){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_USERGROUP_HAVE_USER);
        }
//        result=usergroupDeviceService.getDeviceListByGroupId(id); todo 调device模块判断设备
//        if (result.size()>0){
//            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_USERGROUP_HAVE_DEVICE);
//        }
    }
}
