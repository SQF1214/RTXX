package com.goodyear.xiot.system.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.system.api.model.vo.XiotSystemMenuVo;
import com.goodyear.xiot.system.srv.entity.XiotSystemRoleMenu;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemRoleMenuMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemMenuService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class XiotSystemRoleMenuServiceImplTest {

    @InjectMocks
    private XiotSystemRoleMenuServiceImpl roleMenuService;

    @Mock
    private XiotSystemMenuService menuService;

    @Mock
    private XiotSystemRoleMenuMapper roleMenuMapper;

    @Mock
    private BaseMapper<XiotSystemRoleMenu> baseMapper;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        // 设置反射字段以避免 getBaseMapper 相关的 NullPointerException
        try {
            java.lang.reflect.Field mapperField = roleMenuService.getClass().getSuperclass().getDeclaredField("baseMapper");
            mapperField.setAccessible(true);
            mapperField.set(roleMenuService, baseMapper);
        } catch (Exception e) {
            // 忽略异常
        }
    }

    @Test
    void testRoleMenuServiceInitialization() {
        // 测试XiotSystemRoleMenuServiceImpl是否能正确初始化
        assertNotNull(roleMenuService);
    }

    @Test
    void testGetLoginMenuListByRoleIdWithMenu() {
        // 准备测试数据
        List<XiotSystemRoleMenu> roleMenuList = new ArrayList<>();
        XiotSystemRoleMenu roleMenu = new XiotSystemRoleMenu();
        roleMenu.setRoleId(1L);
        roleMenu.setMenuId(1L);
        roleMenuList.add(roleMenu);

        List<XiotSystemMenuVo> menuVoList = new ArrayList<>();
        XiotSystemMenuVo menuVo = new XiotSystemMenuVo();
        menuVo.setMenuId(1L);
        menuVo.setName("testMenu");
        menuVoList.add(menuVo);

        // 模拟方法调用
        when(baseMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(roleMenuList);
        when(menuService.getThreeLevelMenuListV2(anyList())).thenReturn(menuVoList);

        // 执行测试
        List<XiotSystemMenuVo> result = roleMenuService.getLoginMenuListByRoleId(1L);

        // 验证方法调用
        assertNotNull(result);
        verify(baseMapper, times(1)).selectList(any(LambdaQueryWrapper.class));
        verify(menuService, times(1)).getThreeLevelMenuListV2(anyList());
    }

    @Test
    void testGetLoginMenuListByRoleIdWithoutMenu() {
        // 准备测试数据 - 空的菜单列表
        List<XiotSystemRoleMenu> roleMenuList = new ArrayList<>();

        // 模拟方法调用
        when(baseMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(roleMenuList);

        // 执行测试并验证抛出异常
        assertThrows(BusinessException.class, () -> {
            roleMenuService.getLoginMenuListByRoleId(1L);
        });

        // 验证方法调用
        verify(baseMapper, times(1)).selectList(any(LambdaQueryWrapper.class));
    }
}