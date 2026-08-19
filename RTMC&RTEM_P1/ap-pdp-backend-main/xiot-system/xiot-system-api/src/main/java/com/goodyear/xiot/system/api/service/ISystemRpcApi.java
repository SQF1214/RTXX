package com.goodyear.xiot.system.api.service;

import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.api.FeignInterceptor;
import com.goodyear.xiot.system.api.model.dto.XiotSystemTenantDto;
import com.goodyear.xiot.system.api.model.dto.XiotSystemUserDto;
import com.goodyear.xiot.system.api.model.vo.TeamChangeLogVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import com.goodyear.xiot.system.api.service.hytrix.SystemRpcApiHystrix;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

@FeignClient(
        value = "xiot-system-srv",
        fallback = SystemRpcApiHystrix.class,
        configuration = FeignInterceptor.class,
        contextId = "base")
public interface ISystemRpcApi {

    @RequestMapping(value = "/rpc/system/user/getUserList")
    R <List <XiotSystemUserDto>> getUserList ();

    @RequestMapping(value = "/rpc/system/user/getTenantList")
    R <List <XiotSystemTenantDto>> getTenantList ();

    @RequestMapping(value = "/rpc/system/user/getTenantByTenantId")
    R <XiotSystemTenantDto> getTenantByTenantId (@RequestParam Long tenantId);

    @RequestMapping(value = "/rpc/system/user/getNameById")
    R<Map<Long,String>> getNameById(@RequestParam("userIds") Collection<Long> userIds);

    @RequestMapping(value = "/rpc/system/user/getUserIdUsernameMap")
    R<Map<Long,String>> getUserIdUsernameMap(@RequestParam("userIds") List<Long> userIds);

    @RequestMapping(value = "/rpc/system/dict/list")
    List<XiotSystemDictVo> getDictList (@RequestParam(value = "current", defaultValue = "0") Long current ,
                                           @RequestParam(value = "size", defaultValue = "10") Long size ,
                                           @RequestParam(value = "type", required = false) String type);

    @RequestMapping(value = "/rpc/system/file/getImage")
    byte[] getImage(@RequestParam("path") String path) throws IOException;

    @RequestMapping(value = "/rpc/system/file/delete")
    R<Boolean> deleteFile(@RequestParam String ftpPath) throws IOException;

    @RequestMapping(value = "/rpc/system/user/addUser")
    R<XiotSystemUserDto> addUser(@RequestBody XiotSystemUserDto userDto,
                                 @RequestParam(value = "roleIdList", required = false)List<Long> roleIdList);

    @RequestMapping(value = "/rpc/system/user/addUserGroup")
    R<Long> addUserGroup(@RequestParam Long userGroupId,@RequestParam Long userId);

    @RequestMapping(value = "/rpc/system/user/getUserByUsername")
    R<XiotSystemUserDto> getUserByUsername(@RequestParam String username);

    @RequestMapping(value = "/rpc/system/user/updateLoginInfoById")
    R<XiotSystemUserDto> updateLoginInfoById(@RequestParam Long userId, @RequestParam LocalDateTime loginTime);

    @RequestMapping(value = "/rpc/system/workTeam/getTeamWorkTime")
    R<List<TeamChangeLogVo>> getTeamWorkTime(@RequestParam LocalDateTime startTime, @RequestParam LocalDateTime endTime);



}
