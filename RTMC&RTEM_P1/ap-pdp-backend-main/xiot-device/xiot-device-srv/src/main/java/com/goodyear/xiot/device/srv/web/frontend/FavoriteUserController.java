package com.goodyear.xiot.device.srv.web.frontend;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.read.listener.ReadListener;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.mapper.FavoriteUserMapper;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.device.srv.entity.DataPointConfiguration;
import com.goodyear.xiot.device.srv.entity.FavoriteUser;
import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import com.goodyear.xiot.device.srv.mapper.FavoriteUserMapper;
import com.goodyear.xiot.device.srv.service.DataPointConfigurationService;
import com.goodyear.xiot.device.srv.service.FavoriteUserService;
import com.goodyear.xiot.device.srv.service.SensorConfigurationService;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * <p>
 * 收藏配置信息表 前端控制器
 * </p>
 */
@RestController
@RequestMapping("/favoriteUser")
public class FavoriteUserController {
    @Resource
    private FavoriteUserMapper favoriteUserMapper;
    @Resource
    private FavoriteUserService favoriteUserService;

    /**
     * 获取收藏信息
     */
    @PostMapping("/list")
    public R getList(String isFavorite) {
        LambdaQueryWrapper<FavoriteUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(FavoriteUser::getIsFavorite, isFavorite);
        List<FavoriteUser> favoriteUsers = favoriteUserMapper.selectList(queryWrapper);
        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(favoriteUsers);
        return r;
    }

    @PostMapping("/all")
    public R getAll(@RequestBody FavoriteUser favoriteUser) {
        LambdaQueryWrapper<FavoriteUser> queryWrapper = new LambdaQueryWrapper<>();

        // 如果 favoriteNo 不为空，则添加相等查询条件
        if (StringUtils.isNotBlank(favoriteUser.getFavoriteNo())) {
            queryWrapper.eq(FavoriteUser::getFavoriteNo, favoriteUser.getFavoriteNo());
        }
        // 如果 userId 不为空，则添加相等查询条件
        if (favoriteUser.getUserId() != null) {
            queryWrapper.eq(FavoriteUser::getUserId, favoriteUser.getUserId());
        }
        // 如果 isFavorite 不为空，则添加相等查询条件
        if (StringUtils.isNotBlank(favoriteUser.getIsFavorite())) {
            queryWrapper.eq(FavoriteUser::getIsFavorite, favoriteUser.getIsFavorite());
        }
        if (StringUtils.isNotBlank(favoriteUser.getSort())) {
            queryWrapper.eq(FavoriteUser::getSort, favoriteUser.getSort());
        }
        List<FavoriteUser> favoriteUsers = favoriteUserMapper.selectList(queryWrapper);
        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(favoriteUsers);
        return r;
    }

    @PostMapping("/update")
    public R update(@RequestBody List<FavoriteUser> favoriteUsers) {
        favoriteUserService.updateBatchById(favoriteUsers);
        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    @PostMapping("/saveBatch")
    public R saveBatch(@RequestBody List<FavoriteUser> favoriteUsers) {
        // 用于存放需要保存的唯一记录
        List<FavoriteUser> usersToSave = new ArrayList<>();
        // 用于记录被忽略的重复项的 favoriteNo 和 userId 组合
        List<String> ignoredDuplicates = new ArrayList<>();
        // 遍历原始列表，进行唯一性校验
        for (FavoriteUser user : favoriteUsers) {
            // 检查数据库中是否已存在该组合
            long count = favoriteUserService.count(
                    Wrappers.<FavoriteUser>lambdaQuery()
                            .eq(FavoriteUser::getFavoriteNo, user.getFavoriteNo())
                            .eq(FavoriteUser::getUserId, user.getUserId())
            );

            if (count > 0) {
                // 如果找到重复项，将该记录的组合信息添加到忽略列表中
                ignoredDuplicates.add("favoriteNo: " + user.getFavoriteNo() + ", userId: " + user.getUserId());
            } else {
                // 如果是唯一的新记录，添加到待保存列表中
                usersToSave.add(user);
            }
        }

        // 批量保存或更新唯一的记录
        if (!usersToSave.isEmpty()) {
            favoriteUserService.saveOrUpdateBatch(usersToSave);
        }
        // 准备返回结果
        R r = new R();
        r.setCode(R.SUCCESS);
        // 根据处理结果设置不同的消息
        if (!ignoredDuplicates.isEmpty()) {
            // 如果存在重复项，提示用户
            r.setMsg("有 " + ignoredDuplicates.size() + " 条重复记录已被忽略：[" + String.join(", ", ignoredDuplicates) + "]");
        } else {
            // 没有重复项，所有记录都已处理
            r.setMsg("所有记录均已成功保存。");
        }
        return r;
    }

    @PostMapping("/add")
    public R add(@RequestBody FavoriteUser favoriteUser) {
        favoriteUserMapper.insert(favoriteUser);
        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    @PostMapping("/delete")
    public R delete(@RequestParam Integer id) {
        favoriteUserMapper.deleteById(id);
        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }
}