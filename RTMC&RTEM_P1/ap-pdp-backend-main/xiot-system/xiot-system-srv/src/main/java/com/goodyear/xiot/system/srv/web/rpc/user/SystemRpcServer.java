package com.goodyear.xiot.system.srv.web.rpc.user;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.goodyear.xiot.system.api.model.vo.TeamChangeLogVo;
import com.goodyear.xiot.system.srv.entity.*;
import com.goodyear.xiot.system.srv.service.*;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.XiotSystemFileUtil;
import com.goodyear.xiot.base.controller.BaseClient;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.dto.XiotSystemTenantDto;
import com.goodyear.xiot.system.api.model.dto.XiotSystemUserDto;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import com.goodyear.xiot.system.api.service.ISystemRpcApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.openfeign.FeignClientsConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.*;
import java.net.URLDecoder;
import java.time.LocalDateTime;
import java.util.*;

@Transactional
@Slf4j
@RestController
@Import(FeignClientsConfiguration.class)
public class SystemRpcServer extends BaseClient implements ISystemRpcApi {

    @Autowired // NOSONAR
    XiotSystemUserService userService;
    @Autowired // NOSONAR
    XiotSystemTenantService tenantService;
    @Autowired // NOSONAR
    XiotSystemRoleService roleService;
    @Autowired // NOSONAR
    XiotSystemUsergroupUserService usergroupUserService;
    @Autowired // NOSONAR
    private WorkTeamService workTeamService;

    @Autowired // NOSONAR
    XiotSystemDictService dictService;

    @Autowired // NOSONAR
    private XiotSystemFileUtil fileUtil;
    @Override
    public R<List<XiotSystemUserDto>> getUserList() {

        List<XiotSystemUser> userList = userService.getAll();

        List<XiotSystemUserDto> userDtoList = BeanCopyUtil.copyListProperties(userList, XiotSystemUserDto::new);
        for(XiotSystemUserDto userDto : userDtoList){
            //获取角色信息
            List<XiotSystemRole> roleList = roleService.getRoleListByUserId(userDto.getUserId());
            List<String> roleStrList = new ArrayList<>();
            roleList.forEach(item -> roleStrList.add(item.getName()));
            userDto.setRoleList(roleStrList);

            //获取分组信息
            List<XiotSystemUsergroupUser> usergroupUserList = usergroupUserService.list(new QueryWrapper<XiotSystemUsergroupUser>()
                    .lambda().eq(XiotSystemUsergroupUser::getUserId,userDto.getUserId()));
            List<Long> groupIdList = new ArrayList<>();
            usergroupUserList.forEach(item -> groupIdList.add(item.getGroupId()));
            userDto.setGroupIdList(groupIdList);
        }

        R<List<XiotSystemUserDto>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(userDtoList);
        return r;
    }

    @Override
    public R<List<XiotSystemTenantDto>> getTenantList() {
        List<XiotSystemTenant> tenantList = tenantService.list();
        List<XiotSystemTenantDto> tenantDtoList = BeanCopyUtil.copyListProperties(tenantList, XiotSystemTenantDto::new);

        R<List<XiotSystemTenantDto>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(tenantDtoList);
        return r;
    }

    @Override
    public R<XiotSystemTenantDto> getTenantByTenantId(Long tenantId) {

        XiotSystemTenant tenant = tenantService.getOne(new QueryWrapper<XiotSystemTenant>().lambda().eq(XiotSystemTenant::getTenantId, tenantId));
        XiotSystemTenantDto tenantDto = null;
        if(null != tenant){
            tenantDto = new XiotSystemTenantDto();
            BeanCopyUtil.copyProperties(tenant, tenantDto);
        }

        R<XiotSystemTenantDto> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(tenantDto);
        return r;
    }

    @Override
    public R<Map<Long,String>> getNameById(Collection<Long> userIds) {
        Map<Long,String> resultMap=new HashMap<>();
        for (Long userId : userIds) {
            resultMap.put(userId,userService.getNameById(userId));
        }
        return new R<>(resultMap);
    }


    @Override
    public R<Map<Long,String>> getUserIdUsernameMap(List<Long> userIds) {
        Map<Long,String> resultMap=userService.getUserIdUsernameMap(userIds);
        return new R<>(resultMap);
    }

    @Override
    public List<XiotSystemDictVo> getDictList(Long current, Long size, String type) {
        log.info("getDictList");
        List<XiotSystemDictVo> voPage=dictService.getDictByType(type);
        R r=new R();
        r.setCode(R.SUCCESS);
        r.setData(voPage);
        return voPage;
    }

    @Override
    public byte[] getImage(String path) throws IOException {
        String name= URLDecoder.decode(path,"UTF-8");
        File file =new File(fileUtil.getIcon(name));
        log.info("获取文件:"+name+",存在？"+file.exists()+",路径:"+file.getAbsolutePath());

        FileInputStream inputStream = new FileInputStream(file);
        byte[] bytes = new byte[inputStream.available()];
        inputStream.read(bytes, 0, inputStream.available());
        return bytes;
    }

    @Override
    public R<Boolean> deleteFile(String ftpPath) throws IOException {
        return new R<>(fileUtil.deleteFile(ftpPath));
    }

    @Override
    public R<XiotSystemUserDto> addUser(XiotSystemUserDto userDto, List<Long> roleIdList) {

        XiotSystemUser user = new XiotSystemUser();
        BeanCopyUtil.copyProperties(userDto, user);

        userService.addUser(user, roleIdList);

        BeanCopyUtil.copyProperties(user, userDto);

        R<XiotSystemUserDto> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(userDto);
        return r;
    }

    @Override
    public R<Long> addUserGroup(Long userGroupId, Long userId) {
        XiotSystemUsergroupUser groupVo = new XiotSystemUsergroupUser();
        groupVo.setGroupId(userGroupId);
        groupVo.setUserId(userId);
        groupVo.insert();
        return new R<>(groupVo.getId());
    }

    @Override
    public R<XiotSystemUserDto> getUserByUsername(String username) {

        XiotSystemUser user = userService.getByUserNameFromAll(username);

        XiotSystemUserDto userDto = null;
        if(null != user){
            userDto = new XiotSystemUserDto();
            BeanCopyUtil.copyProperties(user, userDto);

            //获取角色信息
            List<XiotSystemRole> roleList = roleService.getRoleListByUserId(userDto.getUserId());
            List<String> roleStrList = new ArrayList<>();
            roleList.forEach(item -> roleStrList.add(item.getName()));
            userDto.setRoleList(roleStrList);

            //获取分组信息
            List<XiotSystemUsergroupUser> usergroupUserList = usergroupUserService.list(new QueryWrapper<XiotSystemUsergroupUser>()
                    .lambda().eq(XiotSystemUsergroupUser::getUserId,userDto.getUserId()));
            List<Long> groupIdList = new ArrayList<>();
            usergroupUserList.forEach(item -> groupIdList.add(item.getGroupId()));
            userDto.setGroupIdList(groupIdList);
        }

        R<XiotSystemUserDto> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(userDto);
        return r;
    }

    @Override
    public R updateLoginInfoById(Long userId, LocalDateTime loginTime) {
        userService.updateLoginInfoById(userId, loginTime);

        R<XiotSystemUserDto> r = new R<>();
        r.setCode(R.SUCCESS);
        return r;
    }

    @Override
    public R<List<TeamChangeLogVo>>  getTeamWorkTime(@RequestParam LocalDateTime startTime, @RequestParam LocalDateTime endTime){
        List<TeamChangeLogVo> list = workTeamService.getTeamWorkTime(startTime,endTime);
        R<List<TeamChangeLogVo>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(list);
        return r;
    }
}
