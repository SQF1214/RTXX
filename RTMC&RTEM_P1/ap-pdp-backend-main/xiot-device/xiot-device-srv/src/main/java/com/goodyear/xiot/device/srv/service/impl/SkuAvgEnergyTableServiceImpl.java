package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.entity.SkuAvgEnergyTable;
import com.goodyear.xiot.device.srv.mapper.SkuAvgEnergyTableMapper;
import com.goodyear.xiot.device.srv.service.SkuAvgEnergyTableService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(rollbackFor = Exception.class)
public class SkuAvgEnergyTableServiceImpl  extends ServiceImpl<SkuAvgEnergyTableMapper, SkuAvgEnergyTable> implements SkuAvgEnergyTableService {
}
