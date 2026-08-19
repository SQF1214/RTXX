package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.FavoriteUser;
import com.goodyear.xiot.device.srv.mapper.FavoriteUserMapper;
import com.goodyear.xiot.device.srv.service.FavoriteUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(rollbackFor = Exception.class)
public class FavoriteUserServiceImpl  extends ServiceImpl<FavoriteUserMapper, FavoriteUser> implements FavoriteUserService {
}
