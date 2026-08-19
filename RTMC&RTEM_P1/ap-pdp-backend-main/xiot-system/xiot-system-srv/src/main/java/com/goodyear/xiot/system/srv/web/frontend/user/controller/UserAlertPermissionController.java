package com.goodyear.xiot.system.srv.web.frontend.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.srv.entity.UserAlertPermission;
import com.goodyear.xiot.system.srv.service.UserAlertPermissionService;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

@RestController
@RequestMapping("/userAlertPermission")
public class UserAlertPermissionController  extends SystemBaseController {

    @Autowired // NOSONAR
    private UserAlertPermissionService userAlertPermissionService;

    /**
     * 新增用户告警权限信息
     */
    @PostMapping("/add")
    public R add(@RequestBody UserAlertPermission userAlertPermission) {

        // 1. 获取要新增的 userId
        Long userId = userAlertPermission.getUserId();

        // 2. 构建查询条件，检查 userId 是否已存在
        LambdaQueryWrapper<UserAlertPermission> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserAlertPermission::getUserId, userId);

        // 3. 调用 service 的 count 方法进行存在性校验
        long count = userAlertPermissionService.count(queryWrapper);

        // 4. 如果 count > 0，说明该 userId 的记录已存在，返回失败信息
        if (count > 0) {
            R<Object> r = new R<>();
            r.setCode(R.FAIL);
            r.setMsg("User ID already exists.");
            return r;
        }

        // 5. 如果不存在，则执行新增操作并返回成功信息
        userAlertPermissionService.save(userAlertPermission);
        R<Object> r = new R<>();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 删除用户告警权限信息
     */
    @PostMapping("/delete")
    public R delete(@RequestParam Long id) {
        userAlertPermissionService.removeById(id);
        R<Object> r = new R<>();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 更新用户告警权限信息
     */
    @PostMapping("/update")
    public R update(@RequestBody UserAlertPermission userAlertPermission) {
        userAlertPermissionService.updateById(userAlertPermission);
        R<Object> r = new R<>();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 根据ID获取单个用户告警权限信息
     */
    @GetMapping("/get/{id}")
    public R getByUserId(@PathVariable Long id) {
        // 构建查询条件，通过 userId 查找
        LambdaQueryWrapper<UserAlertPermission> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserAlertPermission::getUserId, id);

        // 使用 getOne 方法获取唯一的记录
        UserAlertPermission userAlertPermission = userAlertPermissionService.getOne(queryWrapper);

        R<Object> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(userAlertPermission);
        return r;
    }
}
