package com.goodyear.xiot.alarm.srv.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.AlarmFailureModeVo;
import com.goodyear.xiot.alarm.api.model.vo.AlarmLogVo;
import com.goodyear.xiot.alarm.srv.entity.AlarmFailureMode;
import com.goodyear.xiot.alarm.srv.entity.AlarmFailureModeStatsVo;
import com.goodyear.xiot.alarm.srv.mapper.AlarmFailureModeMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmFailureModeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 故障模式表 服务实现类
 * </p>
 *
 * @author SPF
 * @since 2025-07-22
 */
@Service
public class AlarmFailureModeServiceImpl extends ServiceImpl<AlarmFailureModeMapper, AlarmFailureMode> implements AlarmFailureModeService {

    @Override
    public Page<AlarmFailureMode> pageByData(AlarmFailureModeVo failureModeVo, Page<AlarmFailureMode> page) {

        return baseMapper.pageByData(page,failureModeVo);
    }

    @Override
    public Map<String, Object> getFailureModeStats(String sensorType, LocalDateTime startTime, LocalDateTime endTime) {
        int total = baseMapper.getTotalAlarmCount(sensorType,startTime,endTime);
        List<AlarmFailureModeStatsVo> list = baseMapper.getFailureModeStatsWithZeros(sensorType,startTime,endTime);

        List<Map<String, Object>> pieChartData = new ArrayList<>();
        for (AlarmFailureModeStatsVo item : list) {
            item.setTotalFailureCount(total);
            if (total > 0) {
                item.setFailurePercent((double) item.getFailureCount() * 100 / total);
            } else {
                item.setFailurePercent(0.0);
            }

            Map<String, Object> pieItem = new HashMap<>();
            pieItem.put("name", item.getFailureModeName());
            pieItem.put("value", item.getFailureCount());
            pieChartData.add(pieItem);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("pieData", pieChartData);
        result.put("listData", list);
        return result;
    }
}
