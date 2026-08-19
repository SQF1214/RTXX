package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.srv.entity.UserAlertPermission;
import com.goodyear.xiot.system.srv.mapper.system.UserAlertPermissionMapper;
import com.goodyear.xiot.system.srv.service.UserAlertPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class UserAlertPermissionServiceImpl extends ServiceImpl<UserAlertPermissionMapper, UserAlertPermission> implements UserAlertPermissionService {
}