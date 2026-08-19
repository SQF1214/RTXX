package com.goodyear.xiot.device.srv.web.frontend;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.PmSettingVo;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.device.srv.entity.ExtruderData;
import com.goodyear.xiot.device.srv.entity.PmSetting;
import com.goodyear.xiot.device.srv.entity.SensorConfiguration;
import com.goodyear.xiot.device.srv.mapper.ExtruderDataMapper;
import com.goodyear.xiot.device.srv.mapper.ExtruderStatusMapper;
import com.goodyear.xiot.device.srv.service.ExtrudersDataService;
import com.goodyear.xiot.device.srv.util.ElasticSearchUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import org.apache.commons.lang.StringUtils;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.search.SearchScrollRequest;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.Scroll;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.io.BufferedWriter;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * <p>
 * 挤出机前端控制器
 * </p>
 *
 */
@RestController
@RequestMapping("/Extruders")
public class ExtrudersController {
    @Resource
    private ElasticSearchUtil esUtil;
    @Resource
    private ExtruderDataMapper extruderDataMapper;
    @Resource
    private ExtrudersDataService extrudersDataService;
    /**
     * 挤出机今日工作状态
     */
    @PostMapping("/getWorkStatus")
    public R<Map<String,Object>> getWorkStatus() {
        Map<String,Object> resultMap = new HashMap<>();
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
        // 3. 设置查询条件（示例：匹配查询）
        sourceBuilder.from(0); // 分页起始位置
        sourceBuilder.size(1); // 返回结果数
        sourceBuilder.sort("timestamp", SortOrder.DESC);
        // 4. 执行查询
        SearchResponse searchResponse = esUtil.search("ext3_line_in_prod", sourceBuilder);
        searchResponse.getHits().forEach(hit -> {
            System.out.println(hit.getSourceAsString());
            Map<String,Object> hitMap = hit.getSourceAsMap();
            resultMap.put("pcode",hitMap.get("pcode"));//产品号码
            resultMap.put("Line_in_prod",hitMap.get("Line_in_prod"));//运行状态
            resultMap.put("prod_speed_takeaway",hitMap.get("prod_speed_takeaway"));//生产速度
            resultMap.put("DateTime",hitMap.get("DateTime"));//生产速度
        });
        SearchSourceBuilder sb = new SearchSourceBuilder();
        // 获取当前日期--用于获取当天的es数据
        LocalDate currentDate = LocalDate.now();
        // 定义日期格式
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        DateTimeFormatter countFormatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        //用于判断小停机和正常停机,小停机：1、小于十分钟(600秒，120次)，2、开机后pcode和停机前一致
        int smallDownTime = 0;
        int smallDownCount = 0;
        int runTime = 0;
        int downTime = 0;
        Map<String,String> stopMap = new HashMap<>();
        Map<String,String> runMap = new HashMap<>();
        stopMap.put("stopDateTime",currentDate.format(formatter)+"000000");
        runMap.put("runDateTime",currentDate.format(formatter)+"000000");
        stopMap.put("change","1");//初始化1为允许修改时间，证明当前不是停机状态
        runMap.put("change","1");//初始化1为允许修改时间，证明当前不是运行状态
        Map<String, Object> lastHitMap = null; //NOSONAR
        sb.from(0); // 分页起始位置
        sb.size(9000); // 返回结果数，5秒一条数据，一天正常只有1万多条
        sb.sort("timestamp", SortOrder.ASC);
        sb.query(QueryBuilders.wildcardQuery("DateTime", currentDate.format(formatter)+"*"));
        //sb.query(QueryBuilders.wildcardQuery("DateTime", "20250901*"));
        final Scroll scroll = new Scroll(TimeValue.timeValueMinutes(1L));
        SearchResponse search = esUtil.search("ext3_line_in_prod", sb,scroll);
        List<SearchResponse> serchList =  new ArrayList<>();
        serchList.add(search);
        String scrollId = search.getScrollId();
        SearchHit[] searchHits = search.getHits().getHits();
        while (searchHits.length>0){
            SearchScrollRequest ssr = new SearchScrollRequest(scrollId);
            ssr.scroll(scroll);
            search = esUtil.scroll(ssr);
            scrollId = search.getScrollId();
            searchHits = search.getHits().getHits();
            serchList.add(search);
        }
        for (SearchResponse sr : serchList){
            for (SearchHit hit : sr.getHits()) {
                Map<String, Object> hitMap = hit.getSourceAsMap();
                if(hitMap.get("Line_in_prod") == null || hitMap.get("pcode") == null){
                    continue;
                }
                if (hitMap.get("Line_in_prod").toString().equals("0") || hitMap.get("Line_in_prod").toString().equals("0.0")) {//停机
                    if(stopMap.get("change").equals("1")){
                        stopMap.put("stopDateTime",hitMap.get("DateTime").toString());
                        stopMap.put("change","0");
                    }
                    lastHitMap = hitMap;//停机时记录本次停机的数据，开机后需要与上次停机数据进行比较，用于判断小停机
                    if(runMap.get("change").equals("0")){//突然停机，计算正常开机时间
                        LocalDateTime startTime = LocalDateTime.parse(runMap.get("runDateTime"), countFormatter);
                        LocalDateTime endTime = LocalDateTime.parse(hitMap.get("DateTime").toString(), countFormatter);
                        Duration duration = Duration.between(startTime, endTime);
                        int seconds = Math.toIntExact(duration.getSeconds());
                        //System.out.println("++++++开机时间段："+startTime+"至"+endTime+",此次开机时长："+seconds+"秒");
                        runTime = runTime + seconds;

                    }
                    runMap.put("change","1");
                } else {//开机
                    if(runMap.get("change").equals("1")){
                        runMap.put("runDateTime",hitMap.get("DateTime").toString());
                        runMap.put("change","0");
                    }
                    if(stopMap.get("change").equals("0")){//上次是否为停机状态----突然开机
                        //计算总停机时间=当前时间-开始停机的时间
                        // 解析两个时间字符串
                        LocalDateTime startTime = LocalDateTime.parse(stopMap.get("stopDateTime"), countFormatter);
                        LocalDateTime endTime = LocalDateTime.parse(hitMap.get("DateTime").toString(), countFormatter);
                        // 计算时间差
                        Duration duration = Duration.between(startTime, endTime);
                        int seconds = Math.toIntExact(duration.getSeconds());//停机时间（秒）
                        //System.out.println("停机时间段："+startTime+"至"+endTime+",此次停机时长："+seconds+"秒");
                        if(seconds<600 && hitMap.get("pcode").toString().equals(lastHitMap.get("pcode").toString())){//小停机  //NOSONAR
                            //System.out.println("------小停机------，条件"+seconds+"<600秒，开机时的pcode："+hitMap.get("pcode")+"和之前停机时的pcode："+lastHitMap.get("pcode").toString());
                            smallDownTime = smallDownTime + seconds;//小停机时间
                            smallDownCount ++ ;//小停机次数
                        }else{//正常停机后开机
                            downTime = downTime + seconds;
                        }
                        stopMap.put("change","1");;//开机后停机时间可以重新开始赋值
                    }
                }
            }
        }
        //到当前最新时间点时，故障停机未恢复或一直在开机状态的处理
        if(stopMap.get("change").equals("1")){//停机时间允许改变时，挤出机为开机状态
            LocalDateTime startTime = LocalDateTime.parse(runMap.get("runDateTime"), countFormatter);
            LocalDateTime endTime = LocalDateTime.parse(resultMap.get("DateTime").toString(), countFormatter);
            // 计算时间差
            Duration duration = Duration.between(startTime, endTime);
            //System.out.println("开机时间段："+startTime+"至"+endTime+",此次开机时长："+Math.toIntExact(duration.getSeconds())+"秒");
            runTime = runTime+Math.toIntExact(duration.getSeconds());
        }else{
            LocalDateTime startTime = LocalDateTime.parse(stopMap.get("stopDateTime"), countFormatter);
            LocalDateTime endTime = LocalDateTime.parse(resultMap.get("DateTime").toString(), countFormatter);
            // 计算时间差
            Duration duration = Duration.between(startTime, endTime);
            //System.out.println("停机时间段："+startTime+"至"+endTime+",此次停机时长："+Math.toIntExact(duration.getSeconds())+"秒");
            downTime = downTime+Math.toIntExact(duration.getSeconds());//停机时间（秒）
        }
        resultMap.put("smallDownCount",smallDownCount);//小停机次数
        resultMap.put("smallDownTime",smallDownTime);//小停机时间
        resultMap.put("downTime",(downTime+smallDownTime));//总停机时间
        resultMap.put("runTime",runTime<0?0:runTime);//正常运行时间
        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(resultMap);
        return r;
    }


    /**
     * 计算小停机工作状态数据并入库
     */
    @GetMapping("/calculation")
    public R<Map<String,Object>> getWorkStatus(@RequestParam(value = "startTime", required = false) String sTime,
                                               @RequestParam(value = "endTime", required = false) String eTime) {
        Map<String,Object> rmap = new HashMap<>();
        int all = 0;
        if(StringUtils.isNotBlank(sTime) && StringUtils.isNotBlank(eTime)){
            LocalDate startTime = LocalDate.parse(sTime);
            LocalDate endTime = LocalDate.parse(eTime);

            Long daysBetween = ChronoUnit.DAYS.between(startTime, endTime)<=0?1:ChronoUnit.DAYS.between(startTime, endTime)+1;
            for (int i=0;i<daysBetween;i++){
                LocalDate calculationTime= startTime.plusDays(i);
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
                //查询当前数据库是否有数据
                List<Long> yesterdayDataId = extruderDataMapper.listIdsBydate(calculationTime);
                if (yesterdayDataId.size() > 0) {//有历史数据
                    extruderDataMapper.deleteBatchIds(yesterdayDataId);
                }
                //定义es访问参数
                SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
                //用于判断停机
                int downTime = 0;
                sourceBuilder.from(0); // 分页起始位置
                sourceBuilder.size(9000); // 返回结果数
                sourceBuilder.sort("timestamp", SortOrder.ASC);
                sourceBuilder.query(QueryBuilders.wildcardQuery("DateTime", calculationTime.format(formatter)+"*"));
                final Scroll scroll = new Scroll(TimeValue.timeValueMinutes(1L));
                SearchResponse search = esUtil.search("ext3_line_in_prod", sourceBuilder,scroll);
                List<SearchResponse> serchList =  new ArrayList<>();
                serchList.add(search);
                String scrollId = search.getScrollId();
                SearchHit[] searchHits = search.getHits().getHits();
                while (searchHits.length>0){
                    SearchScrollRequest ssr = new SearchScrollRequest(scrollId);
                    ssr.scroll(scroll);
                    search = esUtil.scroll(ssr);
                    scrollId = search.getScrollId();
                    searchHits = search.getHits().getHits();
                    serchList.add(search);
                }
                int count = yesterdayHandData(serchList);
                all = all + count;
                System.out.println("完成"+calculationTime+"的数据入库,数据量为："+count);
            }
            System.out.println("一共入库数据量为："+all);
        }
        rmap.put("allCount",all);
        R r = new R();
        r.setCode(R.SUCCESS);
        r.setData(rmap);
        return r;
    }
    /**
     * 每天凌晨处理挤出机相关数据
     */
    public int yesterdayHandData(List<SearchResponse> serchList){
        //定义时间格式转换
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        Map<String, Object> lastHitMap = null;
        //记录最后一条数据
        Map<String, Object> hitMap = null;
        //定义时间格式转换
        List<ExtruderData> extruderList = new ArrayList<>();
        ExtruderData ed = null;
        for (SearchResponse sr : serchList){
            for (SearchHit hit : sr.getHits()) {
                hitMap = hit.getSourceAsMap();
                lastHitMap = hit.getSourceAsMap();
                if(hitMap.get("Line_in_prod") == null || hitMap.get("DateTime") == null){
                    continue;
                }
                if (hitMap.get("Line_in_prod").toString().equals("0") || hitMap.get("Line_in_prod").toString().equals("0.0")) {//停机
                    if(ed == null) {//第一次进入停机状态
                        ed = new ExtruderData();
                        ed = yesterdayHandData(ed,hitMap);//赋值
                    }else if(!"0".equals(ed.getLineInProd()) && !"0.0".equals(ed.getLineInProd())){//之前为开机状态，突然停机
                        ed.setEndTime(LocalDateTime.parse(hitMap.get("DateTime").toString(), formatter));
                        // 计算时间差
                        Duration duration = Duration.between(ed.getStartTime(), ed.getEndTime());
                        int seconds = Math.toIntExact(duration.getSeconds());//停机时间（秒）
                        ed.setSeconds((long)seconds);
                        extruderList.add(ed);
                        //突然进入停机状态后进行赋值
                        ed = new ExtruderData();
                        ed = yesterdayHandData(ed,hitMap);//赋值
                    }else{//同样状态的情况下进行参数补全
                        ed = yesterdayHandData(ed,hitMap);//赋值
                    }
                } else {//开机
                    if(ed == null) {//第一次进入开机状态
                        ed = new ExtruderData();
                        ed = yesterdayHandData(ed,hitMap);//赋值
                    }else if(!"1".equals(ed.getLineInProd()) && !"1.0".equals(ed.getLineInProd())){//之前为停机，突然进入开机状态
                        ed.setEndTime(LocalDateTime.parse(hitMap.get("DateTime").toString(), formatter));
                        // 计算时间差
                        Duration duration = Duration.between(ed.getStartTime(), ed.getEndTime());
                        int seconds = Math.toIntExact(duration.getSeconds());//停机时间（秒）
                        ed.setSeconds((long)seconds);
                        //判断小停机
                        if(hitMap.get("pcode") != null && lastHitMap.get("pcode") !=null){
                            if(seconds<600 && hitMap.get("pcode").toString().equals(lastHitMap.get("pcode").toString())) {//小停机
                                ed.setLineInProd("2");//小停机
                            }
                        }else{
                            continue;
                        }
                        extruderList.add(ed);
                        //突然进入开机状态后进行赋值
                        ed = new ExtruderData();
                        ed = yesterdayHandData(ed,hitMap);//赋值
                    }else{//同样状态的情况下进行参数补全
                        ed = yesterdayHandData(ed,hitMap);//赋值
                    }
                }
            }
        }
        if(ed != null){
            ed.setEndTime(LocalDateTime.parse(lastHitMap.get("DateTime").toString(), formatter));
            // 计算时间差
            if(ed.getStartTime() != null && ed.getEndTime() !=null){
                Duration duration = Duration.between(ed.getStartTime(), ed.getEndTime());
                int seconds = Math.toIntExact(duration.getSeconds());//停机时间（秒）
                ed.setSeconds((long)seconds);
            }else{
                ed.setSeconds(0L);
            }
            extruderList.add(ed);
        }
        extrudersDataService.saveBatch(extruderList);
        return extruderList.size();
    }

    public ExtruderData yesterdayHandData(ExtruderData ed,Map<String, Object> hitMap) {
        if(StringUtils.isBlank(ed.getLineInProd()) && hitMap.containsKey("Line_in_prod") && hitMap.get("Line_in_prod") != null){
            if("1".equals(hitMap.get("Line_in_prod").toString()) || "1.0".equals(hitMap.get("Line_in_prod").toString())){
                ed.setLineInProd("1");
            }else{
                ed.setLineInProd("0");
            }
        }
        if(ed.getStartTime()==null && hitMap.containsKey("DateTime") && hitMap.get("DateTime") != null){
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
            ed.setStartTime(LocalDateTime.parse(hitMap.get("DateTime").toString(), formatter));
        }
        if(StringUtils.isBlank(ed.getPcode()) && hitMap.containsKey("pcode") && hitMap.get("pcode") != null){
            ed.setPcode(hitMap.get("pcode").toString());
        }
        if(StringUtils.isBlank(ed.getProdSpeedTakeaway()) && hitMap.containsKey("prod_speed_takeaway") && hitMap.get("prod_speed_takeaway") != null){
            ed.setProdSpeedTakeaway(hitMap.get("prod_speed_takeaway").toString());
        }
        if(StringUtils.isBlank(ed.getDeviceNo()) && hitMap.containsKey("deviceNo") && hitMap.get("deviceNo") != null){
            ed.setDeviceNo(hitMap.get("deviceNo").toString());
        }
        if(StringUtils.isBlank(ed.getProductNo()) && hitMap.containsKey("productNo") && hitMap.get("productNo") != null){
            ed.setProductNo(hitMap.get("productNo").toString());
        }
        return ed;
    }

    /**
     * 小停机明细
     * @return
     */
    /**
     * 获取运维时间设置列表
     *
     * @return
     */
    @RequestMapping(value = "/pageSmallDown", method = RequestMethod.POST)
    public R<Page<ExtruderData>> page(@RequestParam(value = "current", defaultValue = "0") Long current,
                                   @RequestParam(value = "size", defaultValue = "10") Long size,
                                   @RequestParam(value = "startTime", required = false) String sTime,
                                   @RequestParam(value = "endTime", required = false) String eTime) {
        LocalDateTime startTime = null;
        LocalDateTime endTime = null;
        if(StringUtils.isNotBlank(sTime)){
            startTime = LocalDateTime.parse(sTime+"T00:00:00");
        }
        if(StringUtils.isNotBlank(eTime)){
            endTime = LocalDateTime.parse(eTime+"T23:59:59");
        }
        Page<ExtruderData> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);

        page = extruderDataMapper.getExtruderDataForPage(page,startTime,endTime);
        return new R<>(page);
    }


}
