package com.goodyear.xiot.device.srv.store.job;

import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.entity.ExtruderData;
import com.goodyear.xiot.device.srv.entity.ExtruderStatus;
import com.goodyear.xiot.device.srv.entity.XiotDevOffline;
import com.goodyear.xiot.device.srv.mapper.ExtruderDataMapper;
import com.goodyear.xiot.device.srv.mapper.ExtruderStatusMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.service.ExtrudersDataService;
import com.goodyear.xiot.device.srv.service.ExtrudersService;
import com.goodyear.xiot.device.srv.service.XiotDevDeviceService;
import com.goodyear.xiot.device.srv.service.XiotDevOfflineService;
import com.goodyear.xiot.device.srv.util.ElasticSearchUtil;
import com.goodyear.xiot.device.srv.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.search.SearchScrollRequest;
import org.elasticsearch.core.TimeValue;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.Scroll;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * @author guoyong.zheng
 * @version 1.0.0
 * @date 2025/9/5 10:03
 **/
@Component
@Slf4j
public class ExtrudersJob {
    @Resource
    private ExtrudersService extrudersService;
    @Resource
    private ExtruderStatusMapper extruderStatusMapper;
    @Resource
    private ExtrudersDataService extrudersDataService;
    @Resource
    private ExtruderDataMapper extruderDataMapper;
    @Resource
    private ElasticSearchUtil esUtil;

    /**
     * 挤出机相关任务(一分钟一次)
     */
    @Scheduled(cron = "0 * * * * ? ")
    public void deviceHeartJob() {
        //定义时间格式转换
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        //查询当前数据库是否为空，为空跑所有数据，不为空则通过最新一条数据开始计算
        ExtruderStatus extruderStatus = extruderStatusMapper.getNewData();
        //定义es访问参数
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
        //用于判断停机
        int downTime = 0;
        Map<String, Object> lastHitMap = null;
        sourceBuilder.from(0); // 分页起始位置
        sourceBuilder.size(9000); // 返回结果数
        sourceBuilder.sort("timestamp", SortOrder.ASC);
        if(extruderStatus !=null && extruderStatus.getStartTime() !=null){
            sourceBuilder.query(QueryBuilders.rangeQuery("DateTime").gt(extruderStatus.getStartTime().format(formatter)));
        }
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
        if(serchList.size()>0 && extruderStatus !=null){
            extrudersService.removeById(extruderStatus.getId());
        }
        handExtrudeData(serchList);
    }

    public void handExtrudeData(List<SearchResponse> serchList){
        System.out.println("------------------开始处理挤出机停机状态数据-----------------------");
        //记录最后一条数据
        Map<String, Object> hitMap = new HashMap<>();
        //定义时间格式转换
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        List<ExtruderStatus> extruderList = new ArrayList<>();
        ExtruderStatus es = null;
        for (SearchResponse sr : serchList){
            for (SearchHit hit : sr.getHits()) {
                hitMap = hit.getSourceAsMap();
                if(hitMap.get("Line_in_prod") == null || hitMap.get("DateTime") == null){
                    continue;
                }
                if (hitMap.get("Line_in_prod").toString().equals("0") || hitMap.get("Line_in_prod").toString().equals("0.0")) {//停机
                    if(es == null) {
                        es = new ExtruderStatus();
                        es.setLineInProd(hitMap.get("Line_in_prod").toString());
                        es.setStartTime(LocalDateTime.parse(hitMap.get("DateTime").toString(), formatter));
                        if (hitMap.get("pcode") != null) {
                            es.setPcode(hitMap.get("pcode").toString());
                        }
                        if (hitMap.get("prod_speed_takeaway") != null) {
                            es.setProdSpeedTakeaway(hitMap.get("prod_speed_takeaway").toString());
                        }
                        if (hitMap.get("deviceNo") != null) {
                            es.setDeviceNo(hitMap.get("deviceNo").toString());
                        }
                        if (hitMap.get("productNo") != null) {
                            es.setProductNo(hitMap.get("productNo").toString());
                        }
                    }
                } else {//开机
                    if(es != null){
                        es.setEndTime(LocalDateTime.parse(hitMap.get("DateTime").toString(), formatter));
                        // 计算时间差
                        Duration duration = Duration.between(es.getStartTime(), es.getEndTime());
                        int seconds = Math.toIntExact(duration.getSeconds());//停机时间（秒）
                        es.setDownSeconds((long)seconds);
                        extruderList.add(es);
                        es = null;
                    }
                }
            }
        }
        if(es != null){
            es.setEndTime(LocalDateTime.parse(hitMap.get("DateTime").toString(), formatter));
            // 计算时间差
            if(es.getStartTime() != null && es.getEndTime() !=null){
                Duration duration = Duration.between(es.getStartTime(), es.getEndTime());
                int seconds = Math.toIntExact(duration.getSeconds());//停机时间（秒）
                es.setDownSeconds((long)seconds);
            }else{
                es.setDownSeconds(0L);
            }
            extruderList.add(es);
        }
        extrudersService.saveBatch(extruderList);
        System.out.println("完成挤出机停机状态数据处理，共入库："+extruderList.size()+"条数据");
    }

    /**
     * 挤出机相关任务(凌晨处理数据)
     * 另外有一个一小时一次的任务，处理当天的数据
     */
    //@Scheduled(cron = "0 * * * * ? ")
    //@Scheduled(cron = "0 30 0 * * ? ")
    public void yesterdayDataProJob() {
        //定义时间格式转换
        LocalDate yesterday = LocalDate.now().minusDays(1);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");

        //定义es访问参数
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
        //用于判断停机
        int downTime = 0;
        sourceBuilder.from(0); // 分页起始位置
        sourceBuilder.size(9000); // 返回结果数
        sourceBuilder.sort("timestamp", SortOrder.ASC);
        sourceBuilder.query(QueryBuilders.wildcardQuery("DateTime", yesterday.format(formatter)+"*"));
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
        yesterdayHandData(serchList,yesterday);
    }

    /**
     * 挤出机相关任务(凌晨处理数据)
     * 另外有一个每天凌晨处理数据的任务，处理前一天的数据
     */
    //@Scheduled(cron = "0 * * * * ? ")
    @Scheduled(cron = "58 59 * * * ? ")
    public void todayDataProJob() {
        //定义时间格式转换
        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        //定义es访问参数
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();
        sourceBuilder.from(0); // 分页起始位置
        sourceBuilder.size(9000); // 返回结果数
        sourceBuilder.sort("timestamp", SortOrder.ASC);
        sourceBuilder.query(QueryBuilders.wildcardQuery("DateTime", today.format(formatter)+"*"));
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
        yesterdayHandData(serchList,today);
    }


    /**
     * 处理挤出机es相关数据
     */
    public void yesterdayHandData(List<SearchResponse> serchList,LocalDate dateTime){
        //定义时间格式转换
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        Map<String, Object> lastHitMap = null;
        System.out.println("******************开始处理挤出机数据******************时间："+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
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
        //查询当前数据库是否有数据
        List<Long> yesterdayDataId = extruderDataMapper.countByDate(dateTime);
        if (yesterdayDataId.size() > 0 && extruderList.size()>0) {//有历史数据
            extruderDataMapper.deleteBatchIds(yesterdayDataId);
        }
        extrudersDataService.saveBatch(extruderList);
        System.out.println("******************挤出机器数据处理完成，共入库："+extruderList.size()+"条数据");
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
}
