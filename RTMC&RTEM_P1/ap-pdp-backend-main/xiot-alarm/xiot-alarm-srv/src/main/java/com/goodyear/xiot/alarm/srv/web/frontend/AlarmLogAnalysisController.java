package com.goodyear.xiot.alarm.srv.web.frontend;


import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.XiotAlarmEnergyVo;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.base.dto.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.util.List;
import java.util.Map;


/**
 * RTEM报警统计分析
 */
@Slf4j
@RestController
@RequestMapping(value = "/alarm/gty/logAnalysis")
public class AlarmLogAnalysisController {

    @Resource
    private AlarmLogService alarmLogService;
/**
 * 按时间查询分类RETME分类报警数量
 */
@RequestMapping(value = "/alarmCount") //NOSONAR
    public R<Map<String,Object>> alarmCount(@RequestParam(value = "startTime", required = false) String startTime,
                                            @RequestParam(value = "endTime", required = false) String endTime){
    Map<String,Object> map = alarmLogService.alarmRtemCount(startTime, endTime);
    return new R<>(map);
}

/**
 * 按时间查询sku能耗报警数量
 */
@RequestMapping(value = "/skuEnergyCount") //NOSONAR
    public R<Map<String,Object>> skuEnergyCount(@RequestParam(value = "startTime", required = false) String startTime,
                                                @RequestParam(value = "endTime", required = false) String endTime,
                                                @RequestParam(value = "type") int type  ){
    Map<String,Object> map = alarmLogService.skuEnergyCount(startTime, endTime,type);
    return new R<>(map);
}

/**
 * 按时间查询SKU列表
 */
@RequestMapping(value = "/skuList") //NOSONAR
    public R<Page<XiotAlarmEnergyVo>> skuList(@RequestParam(value = "startTime", required = false) String startTime,
                                              @RequestParam(value = "endTime", required = false) String endTime,
                                              @RequestParam(value = "name",required = false) String name ,
                                              @RequestParam(value = "current", defaultValue = "0") int current,
                                              @RequestParam(value = "size", defaultValue = "10") int size){
    Page<XiotAlarmEnergyVo> list = alarmLogService.skuEnergyList(startTime, endTime,name, current, size);
    return new R<>(list);
}

/**
 * 导出列表
 */
@RequestMapping(value = "/export") //NOSONAR
    public void export(@RequestParam(value = "startTime", required = false) String startTime,
                            @RequestParam(value = "endTime", required = false) String endTime,
                            @RequestParam(value = "name",required = false) String name,
                            HttpServletResponse response){
    Page<XiotAlarmEnergyVo> xiotAlarmEnergyVoPage = alarmLogService.skuEnergyList(startTime, endTime, name, 1, Integer.MAX_VALUE);
    List<XiotAlarmEnergyVo> xiotAlarmEnergyVos = xiotAlarmEnergyVoPage.getRecords();
    if(xiotAlarmEnergyVos != null && xiotAlarmEnergyVos.size() > 0){
        xiotAlarmEnergyVos.forEach(xiotAlarmEnergyVo -> {
            xiotAlarmEnergyVo.setSerialNum(xiotAlarmEnergyVos.indexOf(xiotAlarmEnergyVo) + 1);
        });
    }
    response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    response.setCharacterEncoding("utf-8");
    response.setHeader("Content-disposition", "attachment;filename*=UTF-8''SUK能耗报警分析列表.xlsx");
    try {
        EasyExcelFactory.write(response.getOutputStream(), XiotAlarmEnergyVo.class)
                .excelType(ExcelTypeEnum.XLSX)
                .sheet("SUK能耗报警分析列表")
                .doWrite(xiotAlarmEnergyVos);
        // 确保流被正确关闭
        response.getOutputStream().flush();
    } catch (Exception e) {
        try {
            response.reset();
            response.setContentType("application/json;charset=utf-8");
            response.getWriter().write("{\"code\":500,\"msg\":\"导出失败:" + e.getMessage() + "\"}");
        }catch (Exception e1) {
            log.error(e1.getMessage(), e1);
        }
    }
}
}
