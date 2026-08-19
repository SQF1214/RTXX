package com.goodyear.xiot.device.srv.web.frontend.snapshot;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.FaultSnapshot;
import com.goodyear.xiot.device.srv.entity.FaultSnapshotDetail;
import com.goodyear.xiot.device.srv.service.FaultSnapshotDetailService;
import com.goodyear.xiot.device.srv.service.FaultSnapshotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("/faultSnapshotDetails")
public class FaultSnapshotDetailsController {
    @Autowired //NOSONAR
    private FaultSnapshotDetailService faultSnapshotDetailService;

    /**
     * 根据ID删除故障快照
     * @param id 主键ID
     * @return 统一返回结果R
     */
    @PostMapping("/delete/{id}")
    public R delete(@PathVariable Long id) {
        boolean success = faultSnapshotDetailService.removeById(id);
        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(success);
        return r;
    }

    /**
     * 更新故障快照
     * @param faultSnapshot 故障快照实体
     * @return 统一返回结果R
     */
    @PostMapping("/update")
    public R update(@RequestBody FaultSnapshotDetail faultSnapshot) {
        boolean success = faultSnapshotDetailService.updateById(faultSnapshot);
        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(success);
        return r;
    }

    /**
     * 根据ID查询故障快照
     * @param id 主键ID
     * @return 统一返回结果R
     */
    @GetMapping("/get/{id}")
    public R getById(@PathVariable Long id) {
        FaultSnapshotDetail faultSnapshot = faultSnapshotDetailService.getById(id);
        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(faultSnapshot);
        return r;
    }


    /**
     * 分页多条件查询故障快照列表
     *
     * @param query 查询条件，通过请求体传递
     * @return 统一返回结果R
     */
    @PostMapping("/list")
    public R<Page<FaultSnapshotDetail>> list(@RequestBody FaultSnapshotQuery query) {
        // 创建分页对象
        Page<FaultSnapshotDetail> page = new Page<>(query.getPageNum(), query.getPageSize());

        // 创建查询条件包装器
        QueryWrapper<FaultSnapshotDetail> queryWrapper = new QueryWrapper<>();

        // 拼接查询条件，使用 `StringUtils.hasText` 检查字符串是否为空
        if (StringUtils.hasText(query.getArea())) {
            queryWrapper.eq("area", query.getArea());
        }
        if (query.getSnapshotId() != null) {
            queryWrapper.eq("snapshot_id", query.getSnapshotId());
        }
        if (StringUtils.hasText(query.getEquipmentName())) {
            queryWrapper.like("equipment_name", query.getEquipmentName());
        }
        if (StringUtils.hasText(query.getSubPartName())) {
            queryWrapper.like("sub_part_name", query.getSubPartName());
        }
        if (StringUtils.hasText(query.getSensorId())) {
            queryWrapper.like("sensor_Id", query.getSensorId());
        }
        if (StringUtils.hasText(query.getDataPointId())) {
            queryWrapper.eq("data_Point_Id", query.getDataPointId());
        }
        if (StringUtils.hasText(query.getEquipmentPartName())) {
            queryWrapper.like("equipment_part_name", query.getEquipmentPartName());
        }
        queryWrapper.orderByDesc("create_Time");

        // 执行分页查询
        page = faultSnapshotDetailService.page(page, queryWrapper);

        // 返回统一结果
        return new R<>(page);
    }
}
