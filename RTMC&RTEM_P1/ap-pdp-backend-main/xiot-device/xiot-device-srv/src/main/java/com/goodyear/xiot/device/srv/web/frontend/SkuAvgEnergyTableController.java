package com.goodyear.xiot.device.srv.web.frontend;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import com.goodyear.xiot.device.srv.entity.SkuAvgEnergyTable;
import com.goodyear.xiot.device.srv.service.SkuAvgEnergyTableService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.time.LocalDate;

@Slf4j
@RestController
@RequestMapping("/skuAvg")
public class SkuAvgEnergyTableController {
    @Resource
    private SkuAvgEnergyTableService skuAvgEnergyTableService;

    @GetMapping("/{sku}")
    public R<SkuAvgEnergyTable> getSkuAvgBySku(@PathVariable String sku) {
        SkuAvgEnergyTable result = skuAvgEnergyTableService.getOne(
                new LambdaQueryWrapper<SkuAvgEnergyTable>()
                        .eq(SkuAvgEnergyTable::getSku, sku)
                        .eq(SkuAvgEnergyTable::getEndDate, LocalDate.now().minusDays(1))
        );
        return new R<>(result);
    }
}
