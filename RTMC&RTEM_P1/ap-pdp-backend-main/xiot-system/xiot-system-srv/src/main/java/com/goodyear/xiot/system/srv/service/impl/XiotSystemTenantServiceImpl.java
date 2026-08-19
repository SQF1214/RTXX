package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.system.srv.entity.XiotSystemTenant;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemTenantMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemTenantService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 租户表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Service
public class XiotSystemTenantServiceImpl extends ServiceImpl<XiotSystemTenantMapper, XiotSystemTenant> implements XiotSystemTenantService {

}
