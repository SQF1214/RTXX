package com.goodyear.xiot.oauth.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.goodyear.xiot.oauth.service.ResourceService;
import com.goodyear.xiot.oauth.constant.RedisConstant;
import com.goodyear.xiot.oauth.service.ResourceService;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 资源与角色匹配关系管理业务类
 */
@Service
public class ResourceServiceImpl implements ResourceService {

  private final RedisTemplate<String, Object> redisTemplate;

  public ResourceServiceImpl(RedisTemplate<String, Object> redisTemplate) {
    this.redisTemplate = redisTemplate;
  }

  @PostConstruct
  public void initData() {
    System.out.println("**********初始化redis数据************");
    Map<String, List<String>> resourceRolesMap = new TreeMap<>();
    resourceRolesMap.put("/resource/hello", CollUtil.toList("ADMIN"));
    resourceRolesMap.put("/alarm/hello", CollUtil.toList("ADMIN"));
    resourceRolesMap.put("/system/hello", CollUtil.toList("ADMIN", "USER"));
    resourceRolesMap.put("/system/user/currentUser", CollUtil.toList("ADMIN", "USER"));
    redisTemplate.opsForHash().putAll(RedisConstant.RESOURCE_ROLES_MAP, resourceRolesMap);
  }
}
