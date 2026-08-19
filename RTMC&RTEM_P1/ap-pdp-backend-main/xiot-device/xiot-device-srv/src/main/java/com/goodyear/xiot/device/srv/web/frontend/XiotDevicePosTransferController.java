package com.goodyear.xiot.device.srv.web.frontend;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.entity.XiotDevicePosTransfer;
import com.goodyear.xiot.device.srv.mapper.XiotDevicePosTransferMapper;
import com.goodyear.xiot.device.srv.service.XiotDevicePosTransferService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.vo.PosTransAddVo;
import com.goodyear.xiot.device.api.model.vo.PosTransReqVo;
import com.goodyear.xiot.device.api.model.vo.PosTransVo;
import com.goodyear.xiot.device.srv.entity.XiotDevicePosTransfer;
import com.goodyear.xiot.device.srv.mapper.XiotDevicePosTransferMapper;
import com.goodyear.xiot.device.srv.service.XiotDevicePosTransferService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * <p>
 * 设备点位迁移记录表 前端控制器
 * </p>
 *
 * @author 余卫青
 * @since 2024-01-03
 */
@RestController
@RequestMapping("/dev/posTransfer")
@Api(tags = "设备点位迁移控制器")
public class XiotDevicePosTransferController {
    @Resource
    private XiotDevicePosTransferMapper transferMapper;
    @Resource
    private XiotDevicePosTransferService transferService;

    @PostMapping("/page")
    @ApiOperation("获取所有的点位迁移记录")
    public R<Page<PosTransVo>> getAll(Page<PosTransVo> page, @RequestBody PosTransReqVo resvo) {
        QueryWrapper<PosTransVo> qw = Wrappers.<PosTransVo>query().like(StrUtil.isNotBlank(resvo.getDevNo()), "device.dev_no", resvo.getDevNo())
                .eq(resvo.getProdId() != null, "device.prod_id", resvo.getProdId())
                .and(StrUtil.isNotBlank(resvo.getKeyword()), e -> e.like("pos_trans.target_pos_id", resvo.getKeyword())
                        .or()
                        .like("device.dev_name", resvo.getKeyword())
                        .or()
                        .like("systemuser.username", resvo.getKeyword())

                )
                .ge(resvo.getStartTime() != null, "pos_trans.create_time", resvo.getStartTime())
                .lt(resvo.getEndTime() != null, "pos_trans.create_time", resvo.getEndTime())
                .orderByDesc("pos_trans.create_time");
        Page<PosTransVo> voPage = transferMapper.getAll(page, qw);
        return new R<>(voPage);
    }

    @PostMapping("/create")
    @ApiOperation("新增设备点位迁移记录")
    public R<XiotDevicePosTransfer> add(@RequestBody @Validated PosTransAddVo addVo) {
        return transferService.create(addVo);
    }

    @PostMapping("/delete")
    @ApiOperation("删除设备点位迁移记录")
    private R<Long> delete(@RequestParam Long id) {
        transferService.removeById(id);
        return new R<>(id);
    }
}
