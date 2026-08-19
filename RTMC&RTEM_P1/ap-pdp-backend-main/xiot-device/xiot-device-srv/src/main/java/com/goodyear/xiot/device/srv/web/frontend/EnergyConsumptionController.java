package com.goodyear.xiot.device.srv.web.frontend;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.device.srv.entity.EnergyConsumption;
import com.goodyear.xiot.device.srv.entity.PmSetting;
import com.goodyear.xiot.device.srv.entity.SkuAvgEnergyTable;
import com.goodyear.xiot.device.srv.mapper.EnergyConsumptionMapper;
import com.goodyear.xiot.device.srv.mapper.PmSettingMapper;
import com.goodyear.xiot.device.srv.service.EnergyConsumptionService;
import com.goodyear.xiot.device.srv.util.ElasticSearchUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * <p>
 * 能耗预计设置表 控制器
 * </p>
 *
 */
@Slf4j
@RestController
@RequestMapping("/energyConsumption")
public class EnergyConsumptionController {

    @Resource
    private EnergyConsumptionService energyConsumptionService;
    @Resource
    private EnergyConsumptionMapper energyConsumptionMapper;
    @Resource
    private PmSettingMapper pmSettingMapper;
    @Resource
    private ElasticSearchUtil esUtil;

    /**
     * 根据ID获取能耗预计设置
     */
    @OperatorLog(operation = "根据ID获取能耗预计设置", operatorType = OperatorType.SYSTEM)
    @GetMapping("/{id}")
    public R<EnergyConsumption> getEnergyConsumptionById(@PathVariable Long id) {
        EnergyConsumption energyConsumption = energyConsumptionService.getById(id);
        return new R<>(energyConsumption);
    }

    /**
     * 新增或修改能耗预计设置
     */
    @OperatorLog(operation = "新增或修改能耗预计设置", operatorType = OperatorType.SYSTEM)
    @PostMapping("/add")
    public R addEnergyConsumption(@RequestBody EnergyConsumption energyConsumption) {
        if(StringUtils.isBlank(energyConsumption.getType()) || !"1,2,3".contains(energyConsumption.getType())){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION
                    .setMsg("类型参数错误"));
        }
        int i = 0;
        if(energyConsumption.getId() != null && energyConsumption.getId() > 0){//修改
            i = energyConsumptionService.count(new LambdaQueryWrapper<EnergyConsumption>()
                    .eq(EnergyConsumption::getType, energyConsumption.getType()).ne(EnergyConsumption::getId, energyConsumption.getId()));
            if(i > 0) {
                throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION
                        .setMsg("该类型已设置，请检查类型参数"));
            }
            i = energyConsumptionService.count(new LambdaQueryWrapper<EnergyConsumption>()
                    .eq(EnergyConsumption::getId, energyConsumption.getId()));
            if(i == 0) {
                throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION
                        .setMsg("数据不存在，请检查参数"));
            }

        }else{//新增
            i = energyConsumptionService.count(new LambdaQueryWrapper<EnergyConsumption>()
                    .eq(EnergyConsumption::getType, energyConsumption.getType()));
            if(i > 0){
                throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION
                        .setMsg("该类型已设置，请检查类型参数"));
            }
        }
        energyConsumptionService.saveOrUpdate(energyConsumption);
        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }


    /**
     * 删除能耗预计设置
     */
    @OperatorLog(operation = "删除能耗预计设置", operatorType = OperatorType.SYSTEM)
    @GetMapping("/delete/{id}")
    public R deleteEnergyConsumption(@PathVariable Long id) {
        energyConsumptionService.removeById(id);
        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 获取能耗预计设置列表
     *
     * @param search
     * @return
     */
//    @OperatorLog(operation = "获取能耗预计设置列表", operatorType = OperatorType.SYSTEM)
    @RequestMapping(value = "/page", method = RequestMethod.POST)
    public R<Page<EnergyConsumption>> page(@RequestParam(value = "search", required = false) String search,
                                  @RequestParam(value = "current", defaultValue = "0") Long current,
                                  @RequestParam(value = "size", defaultValue = "10") Long size) {

        Page<EnergyConsumption> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);
        page = energyConsumptionMapper.pageEnergyConsumption(page,search);
        return new R<>(page);
    }

    /**
     * 查询能耗统计相关数据
     * @return
     */
//    @OperatorLog(operation = "查询能耗统计相关数据", operatorType = OperatorType.SYSTEM)
    @RequestMapping(value = "/getEnergyData", method = RequestMethod.POST)
    public R<Map<String,Object>> getEnergyData(){
        Map<String,Object> resultMap = new HashMap<>();
        try {
            // 获取当前日期--用于获取当天的es数据
            LocalDate currentDate = LocalDate.now();
            // 定义日期格式
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            //设备生产时间
            String pmDate = currentDate.format(formatter);
            PmSetting pmSetting = pmSettingMapper.getPmSettingByDate(pmDate);
            if(pmSetting != null){//判断是否设置运维时间
                if(pmSetting.getStartTime()!=null){
                    resultMap.put("pmStartTime",pmSetting.getStartTime());
                }else{
                    resultMap.put("pmStartTime","");
                }
                if(pmSetting.getEndTime()!=null){
                    resultMap.put("pmEndTime",pmSetting.getEndTime());
                }else{
                    resultMap.put("pmEndTime","");
                }
                resultMap.put("producTime",24L-pmSetting.getPmNum());
            }else{
                resultMap.put("producTime",24);
                resultMap.put("pmEndTime","");
                resultMap.put("pmStartTime","");
            }
            log.info("111111111运维时间设置表查询完成");
            //预计能耗
            Page<EnergyConsumption> page  = energyConsumptionMapper.pageEnergyConsumption(new Page<>(),null);
            List<EnergyConsumption> ecList = page.getRecords();
            if(ecList.size()>0){
                for (EnergyConsumption ec : ecList){
                    if(ec.getType().equals("1")){//1：电能，
                        resultMap.put("power",ec.getCoefficient()*ec.getConsumption());
                    }else if(ec.getType().equals("2")){//2：蒸汽，
                        resultMap.put("steam",ec.getCoefficient()*ec.getConsumption());
                    }else{//3、压缩空气
                        resultMap.put("compressionAir",ec.getCoefficient()*ec.getConsumption());
                    }
                }
            }else{
                resultMap.put("power",0);
                resultMap.put("steam",0);
                resultMap.put("compressionAir",0);
            }
            log.info("222222预计能耗查询完成");
            //sku主电机能耗
            SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
            sourceBuilder.from(0); // 分页起始位置
            sourceBuilder.size(1); // 返回结果数
            sourceBuilder.sort("timestamp", SortOrder.DESC);
            // 执行查询
            SearchResponse searchResponse = esUtil.search("device_metrics_electricity_ms_sku", sourceBuilder);
            log.info("3333333333333已查询到es的sku数据");
            searchResponse.getHits().forEach(hit -> {
                System.out.println(hit.getSourceAsString());
                Map<String,Object> hitMap = hit.getSourceAsMap();
                if(hitMap.get("sku")!=null){
                    resultMap.put("sku",hitMap.get("sku"));//sku名称
                }else{
                    resultMap.put("sku","");
                }
                if(hitMap.get("energy") !=null ){
                    resultMap.put("energyNow",hitMap.get("energy"));//当前能耗
                }else{
                    resultMap.put("energyNow",0);
                }
            });
            log.info("444444444es的sku数据处理完成，开始查询近三十日能耗");
            if(resultMap.containsKey("sku") && StringUtils.isNotBlank(resultMap.get("sku").toString())){//查询近三十日能耗
                BigDecimal energyMonth = energyConsumptionMapper.getSkuEnergyForMonth(resultMap.get("sku").toString());
                if(energyMonth ==null || energyMonth.equals(BigDecimal.ZERO)){
                    resultMap.put("energyMonth","0");
                }else{
                    resultMap.put("energyMonth",energyMonth.toString());
                }
            }else{
                resultMap.put("energyMonth","0");
            }
            log.info("5555555555555查询最新一天的suk平均能耗");
            //查询最新一天的suk平均能耗
            List<SkuAvgEnergyTable> list = energyConsumptionMapper.listSkuAvgNew();
            Map<String,BigDecimal> skuavgMap= new HashMap<>();
            if(list.size()>0){
                for (SkuAvgEnergyTable saet : list){
                    skuavgMap.put(saet.getSku(),saet.getEnergy());
                }
            }

            //计算今日0点的时间戳
            long timestamp = parseToTimestamp(pmDate+" 00:00:00");
            //查询今日以生产的sku
            SearchSourceBuilder ssb = new SearchSourceBuilder();
            ssb.query(QueryBuilders.rangeQuery("timestamp").gt(timestamp));
            ssb.from(0); // 分页起始位置
            ssb.size(9000); // 返回结果数
            ssb.sort("timestamp", SortOrder.DESC);
            // 执行查询
            SearchResponse sr = esUtil.search("device_metrics_electricity_ms_sku", ssb);
            int gt = 0;//高于
            int lt = 0;//低于
            int soft = 0;//软胶
            int hard = 0;//硬胶
            BigDecimal ey = new BigDecimal("30");//判断软硬胶
            log.info("6666666判断软硬胶");
            for (SearchHit hit : sr.getHits()) {//处理查询结果
                if(hit == null){
                    continue;
                }
                Map<String, Object> hitMap = hit.getSourceAsMap();
                if(!hitMap.containsKey("sku") || StringUtils.isEmpty(hitMap.get("sku").toString())){
                    continue;
                }
                String sku = hitMap.get("sku").toString();
                BigDecimal sku_ey = new BigDecimal(hitMap.get("energy").toString());
                if (StringUtils.isNotBlank(sku) || sku_ey != null) {//判断高低
                    BigDecimal energy = skuavgMap.get(sku);
                    if (energy!=null && sku_ey.compareTo(energy) >= 0) {
                        gt ++;
                    } else {
                        lt ++;
                    }
                }
                if(sku_ey != null && sku_ey.compareTo(ey) >= 0){
                    hard ++;
                }else{
                    soft ++;
                }
            }
            resultMap.put("gt",gt);
            resultMap.put("lt",lt);
            resultMap.put("soft",soft);
            resultMap.put("hard",hard);
            return new R<>(resultMap);
        }catch (Exception e){
            System.err.println("7777错误信息");
            log.error(e.getMessage(), e);
        }
        return new R<>(resultMap);
    }



    private static final ZoneId BEIJING_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // 获取当前北京时间的毫秒级时间戳
    public static long currentBeijingTimestamp() {
        return Instant.now().atZone(BEIJING_ZONE).toInstant().toEpochMilli();
    }

    // 将北京时间字符串转为时间戳
    public static long parseToTimestamp(String beijingTime) {
        LocalDateTime ldt = LocalDateTime.parse(beijingTime, DT_FORMAT);
        return ldt.atZone(BEIJING_ZONE).toInstant().toEpochMilli();
    }

    // 将时间戳转为北京时间字符串
    public static String formatFromTimestamp(long timestamp) {
        return Instant.ofEpochMilli(timestamp)
                .atZone(BEIJING_ZONE)
                .format(DT_FORMAT);
    }


}