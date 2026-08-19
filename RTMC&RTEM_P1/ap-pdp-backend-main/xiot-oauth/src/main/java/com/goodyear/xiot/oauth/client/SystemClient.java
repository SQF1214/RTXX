package com.goodyear.xiot.oauth.client;

import com.goodyear.xiot.system.api.log.rpc.ISystemLogRpcApi;
import com.goodyear.xiot.system.api.model.dto.XiotSystemTenantDto;
import com.goodyear.xiot.system.api.model.dto.XiotSystemUserDto;
import com.goodyear.xiot.system.api.model.dto.log.XiotSystemLogDto;
import com.goodyear.xiot.system.api.service.ISystemRpcApi;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.model.dto.XiotSystemTenantDto;
import com.goodyear.xiot.system.api.model.dto.XiotSystemUserDto;
import com.goodyear.xiot.system.api.service.ISystemRpcApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestBody;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
public class SystemClient {

    @Autowired // NOSONAR
    private ISystemRpcApi systemRpcApi;

    @Autowired // NOSONAR
    private ISystemLogRpcApi systemLogRpcApi;


    public List<XiotSystemUserDto> getUserList(){
        R<List<XiotSystemUserDto>> r = systemRpcApi.getUserList();
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }

    public List<XiotSystemTenantDto> getTenantList(){
        R<List<XiotSystemTenantDto>> r = systemRpcApi.getTenantList();
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }

    public XiotSystemTenantDto getTenantByTenantId(Long tenantId){
        R<XiotSystemTenantDto> r = systemRpcApi.getTenantByTenantId(tenantId);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }

    public XiotSystemUserDto addUser(XiotSystemUserDto userDto, List<Long> roleIdList){
        R<XiotSystemUserDto> r = systemRpcApi.addUser(userDto, roleIdList);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }

    public Long addUserGroup(Long userGroupId, Long userId) {
        R<Long> r = systemRpcApi.addUserGroup(userGroupId, userId);
        if (r.getCode().equals("0000")) {
            return r.getData();
        } else {
            return null;//todo 统一异常处理
        }
    }

    public XiotSystemUserDto getUserByUsername(String username){
        R<XiotSystemUserDto> r = systemRpcApi.getUserByUsername(username);
        if(r.getCode().equals("0000")){
            return r.getData();
        }else{
            return null;//todo 统一异常处理
        }
    }

    public void updateLoginInfoById(Long userId, LocalDateTime loginTime){
        systemRpcApi.updateLoginInfoById(userId, loginTime);
    }

    public void addLog(XiotSystemLogDto systemLogDto){
        systemLogRpcApi.addLog(systemLogDto);
    }
}