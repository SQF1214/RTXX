package com.goodyear.xiot.alarm.srv.web.frontend;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.constant.AlarmBizConstant;
import com.goodyear.xiot.alarm.api.model.vo.AlarmLogVo;
import com.goodyear.xiot.alarm.srv.client.SystemRpcClient;
import com.goodyear.xiot.alarm.srv.entity.*;
import com.goodyear.xiot.alarm.srv.mapper.AlarmDataAnalysisMapper;
import com.goodyear.xiot.alarm.srv.mapper.AnalyzeCardConfMapper;
import com.goodyear.xiot.alarm.srv.service.AlarmLogService;
import com.goodyear.xiot.alarm.srv.service.AnalyzeCardConfService;
import com.goodyear.xiot.base.controller.BaseController;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.excelutil.ExcelUtil;
import com.goodyear.xiot.base.utils.excelutil.FileDownloadUtils;
import com.goodyear.xiot.device.api.model.vo.AlarmConditionVo;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.TeamChangeLogVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemRoleVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemUserVo;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * <p>
 * 报警数据分析 前端控制器
 * </p>
 *
 */
@RestController
@RequestMapping(value = "/alarm/dataAnalysis")
public class AlarmDataAnalysisController extends BaseController {

    @Resource
    private AlarmDataAnalysisMapper alarmDataAnalysisMapper;
    @Resource
    private AnalyzeCardConfMapper analyzeCardConfMapper;
    @Autowired // NOSONAR
    private AnalyzeCardConfService analyzeCardConfService;
    @Autowired // NOSONAR
    private SystemRpcClient systemRpcClient;

    /**
     * 新增或保存分析卡片
     */
    @OperatorLog(operation = "新增或保存分析卡片", operatorType = OperatorType.SYSTEM, isBusiness = true)
    @RequestMapping(value="/analyzeCard/add",method=RequestMethod.POST)
    public R addAnalyzeCard(@RequestBody AnalyzeCardConf analyzeCardConf){
        //参数判断
        if(StringUtils.isBlank(analyzeCardConf.getModule()) ||
                !"rtmc,rtem".contains(analyzeCardConf.getModule())){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("模块参数错误"));
        }
        System.out.println("1,2".contains(analyzeCardConf.getType()));
        if(StringUtils.isBlank(analyzeCardConf.getType()) ||
                !"1,2".contains(analyzeCardConf.getType())){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("路径类型错误"));
        }
        if("1".equals(analyzeCardConf.getType()) && StringUtils.isBlank(analyzeCardConf.getPath())){//通过path配置
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("路径参数错误"));
        }
        if("2".equals(analyzeCardConf.getType()) &&
                (StringUtils.isBlank(analyzeCardConf.getZhUrl()) || StringUtils.isBlank(analyzeCardConf.getEnUrl()))){//通过path配置
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("路径参数错误"));
        }
        LocalDateTime ldt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        //开始保存
        if(analyzeCardConf.getId()==null){//新增
            //判断重复
            int total = analyzeCardConfMapper.getByNo(analyzeCardConf.getFavoriteNo());
            if(total>0){
                throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("该编号已存在，请检查"));
            }
            analyzeCardConf.setCreateTime(ldt);
            analyzeCardConf.setCreateTime(ldt);
            analyzeCardConfService.save(analyzeCardConf);
        }else{//修改
            //判断重复
            int total = analyzeCardConfMapper.getOtherByNo(analyzeCardConf);
            if(total>0){
                throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("该编号已存在，请检查"));
            }
            AnalyzeCardConf acc= analyzeCardConfService.getById(analyzeCardConf.getId());
            if(acc == null){
                throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("数据不存在"));
            }
            analyzeCardConf.setUpdateTime(ldt);
            analyzeCardConf.setCreateTime(acc.getCreateTime());
            analyzeCardConfService.updateById(analyzeCardConf);
        }
        return new R(analyzeCardConf);
    }
    @OperatorLog(operation = "删除分析卡片配置", operatorType = OperatorType.SYSTEM)
    @GetMapping("/analyzeCard/delete/{id}")
    public R deleteById(@PathVariable Integer id) {
        analyzeCardConfService.removeById(id);
        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }
    /**
     * 分页查询分析卡片配置
     * @param current
     * @param size
     * @return
     */
    @RequestMapping(value = "/analyzeCard/page", method = {RequestMethod.POST})
    public R<Page<AnalyzeCardConf>> page(@RequestBody AnalyzeCardConf analyzeCardConf,
                                         @RequestParam(value = "current", defaultValue = "0") Long current,
                                         @RequestParam(value = "size", defaultValue = "10") Long size) {

        Page<AnalyzeCardConf> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);
        page = analyzeCardConfService.pageByData(page,analyzeCardConf);
        return new R<>(page);
    }



    /**
     * 设备停机分析
     * @return
     */
    @RequestMapping(value="/listMetrics",method=RequestMethod.GET)
    public R listMetrics(@RequestParam(value = "startTime", required = false) String sTime,
                         @RequestParam(value = "endTime", required = false) String eTime){
        LocalDateTime startTime = LocalDateTime.parse(sTime+"T00:00:00");
        LocalDateTime endTime = LocalDateTime.parse(eTime+"T23:59:59");
        Map<String,Object> rmap = new HashMap<>();
        if(startTime == null || endTime == null){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("起止时间参数不能为空"));
        }
        Long daysBetween = ChronoUnit.DAYS.between(startTime, endTime)+1;
        //查询开机时间
        Long pos = alarmDataAnalysisMapper.getPowerOnSeconds(startTime, endTime);
        if(pos==null){
            pos=0L;
        }
        BigDecimal percentage = new BigDecimal(pos)
                .multiply(new BigDecimal(100))
                .divide(new BigDecimal(daysBetween*24*60*60), 4, RoundingMode.HALF_UP);

        // 2. 保留两位小数
        percentage = percentage.setScale(2, RoundingMode.HALF_UP);
        rmap.put("powerOnRate",percentage);//开机率
        rmap.put("smallDownNum",alarmDataAnalysisMapper.getLowDownCount(startTime, endTime));//小停机次数
        //运行时间趋势
        List<Map<String,Double>> runTime_day = alarmDataAnalysisMapper.countRunTimeByDay(startTime,endTime);
        List<Map<String,Object>> runTime_week = alarmDataAnalysisMapper.countRunTimeByWeek(startTime,endTime);
        List<Map<String,Object>> runTime_month = alarmDataAnalysisMapper.countRunTimeByMonth(startTime,endTime);
        rmap.put("runTime_day",runTime_day);
        rmap.put("runTime_week",runTime_week);
        rmap.put("runTime_month",runTime_month);
        //小停机趋势SmallDownNum
        List<Map<String,Object>> smallDownNum_day = alarmDataAnalysisMapper.countSmallDownNumByDay(startTime,endTime);
        List<Map<String,Object>> smallDownNum_week = alarmDataAnalysisMapper.countSmallDownNumByWeek(startTime,endTime);
        List<Map<String,Object>> smallDownNum_month = alarmDataAnalysisMapper.countSmallDownNumByMonth(startTime,endTime);
        rmap.put("smallDownNum_day",smallDownNum_day);
        rmap.put("smallDownNum_week",smallDownNum_week);
        rmap.put("smallDownNum_month",smallDownNum_month);
        R<Map<String,Object>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(rmap);
        return r;
    }

    /**
     * 报警分布
     * @return
     */
    @RequestMapping(value="/alarmDistribution",method=RequestMethod.GET)
    public R alarmDistribution(@RequestParam(value = "startTime", required = false) String sTime,
                               @RequestParam(value = "endTime", required = false) String eTime){
        LocalDate startTime = LocalDate.parse(sTime);
        LocalDate endTime = LocalDate.parse(eTime).plusDays(1);
        List<Map<String,Object>> rmap = new ArrayList<>();
        if(startTime == null || endTime == null){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("起止时间参数不能为空"));
        }
        //查询部件类型
        List<String> epNameList = alarmDataAnalysisMapper.getEquipmentNams();
        rmap = alarmDataAnalysisMapper.getAlarmByEquipment(epNameList,startTime,endTime);
        R<List<Map<String,Object>>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(rmap);
        return r;
    }



    /**
     * 报警分布-通过故障模式和部件类型统计
     * @return
     */
    @RequestMapping(value="/getAlarmByEname",method=RequestMethod.GET)
    public R getAlarmByEname(@RequestParam(value = "startTime", required = false) String sTime,
                             @RequestParam(value = "endTime", required = false) String eTime,
                             @RequestParam(value = "eName", required = false) String eName){
        LocalDate startTime = LocalDate.parse(sTime);
        LocalDate endTime = LocalDate.parse(eTime).plusDays(1);
        List<Map<String,Object>> rmap = new ArrayList<>();
        if(startTime == null || endTime == null){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("起止时间参数不能为空"));
        }
        //处理部件类型
        List<String> epNameList = alarmDataAnalysisMapper.getEquipmentNams();;
        if(StringUtils.isNotBlank(eName)){
            String[] eNames = eName.split(",");
            epNameList = Arrays.asList(eNames);
        }
        rmap = alarmDataAnalysisMapper.getAlarmByEname(epNameList,startTime,endTime);
        R<List<Map<String,Object>>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(rmap);
        return r;
    }

    /**
     * 报警趋势分析
     * @return
     */
    @RequestMapping(value="/getAlarmTrend",method=RequestMethod.GET)
    public R getAlarmTrend(@RequestParam(value = "startTime", required = false) String sTime,
                           @RequestParam(value = "endTime", required = false) String eTime,
                           @RequestParam(value = "eName", required = false) String eName,
                           @RequestParam(value = "subPartName", required = false) String subPartName,
                           @RequestParam(value = "level", required = false) String level){
        LocalDate startTime = LocalDate.parse(sTime);
        LocalDate endTime = LocalDate.parse(eTime).plusDays(1);
        Long daysBetween = ChronoUnit.DAYS.between(startTime, endTime);
        Map<String,Object> rmap = new HashMap<>();
        if(startTime == null || endTime == null){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("起止时间参数不能为空"));
        }
        //查询整体总数
        List<String> enList = alarmDataAnalysisMapper.getEquipmentNams();
        int allTotal = alarmDataAnalysisMapper.getAlarmCount(enList,null,null,startTime,endTime);
        //条件查询总数
        //----处理部件类型
        List<String> epNameList = new ArrayList<>();
        List<String> spNameList = new ArrayList<>();
        if(StringUtils.isNotBlank(eName)){
            String[] eNames = eName.split(",");
            if(eNames != null && eNames.length>0){
                epNameList = Arrays.asList(eNames);
            }
        }else{
            epNameList = enList;
        }
        //----处理子部件类型
        if(StringUtils.isNotBlank(subPartName)){
            String[] subPartNames = subPartName.split(",");
            if(subPartNames != null && subPartNames.length>0){
                spNameList = Arrays.asList(subPartNames);
            }
        }
        int total = alarmDataAnalysisMapper.getAlarmCount(epNameList,spNameList,null,startTime,endTime);
        //严重报警
        int seriousTotal = alarmDataAnalysisMapper.getAlarmCount(epNameList,spNameList,"2",startTime,endTime);
        //一般报警
        int averagetTotal = alarmDataAnalysisMapper.getAlarmCount(epNameList,spNameList,"1",startTime,endTime);
        //日均报警
        double avgTotal = 0;
        if(daysBetween>=0){
            BigDecimal bdDividend = new BigDecimal(total);
            BigDecimal bdDivisor = new BigDecimal(daysBetween);
            avgTotal = bdDividend.divide(bdDivisor, 2, RoundingMode.HALF_UP).doubleValue();
        }
        rmap.put("allTotal",allTotal);
        rmap.put("total",total);
        rmap.put("seriousTotal",seriousTotal);
        rmap.put("averagetTotal",averagetTotal);
        rmap.put("avgTotal",avgTotal);
        //按年月日查询
        List<Map<String,Object>> countDay = alarmDataAnalysisMapper.getAlarmCountByday(epNameList,spNameList,level,startTime,LocalDate.parse(eTime));
        List<Map<String,Object>> countWeek = alarmDataAnalysisMapper.getAlarmCountByWeek(epNameList,spNameList,level,startTime,LocalDate.parse(eTime));
        List<Map<String,Object>> countMonth = alarmDataAnalysisMapper.getAlarmCountByMonth(epNameList,spNameList,level,startTime,LocalDate.parse(eTime));
        rmap.put("countDay",countDay);
        rmap.put("countWeek",countWeek);
        rmap.put("countMonth",countMonth);
        R<Map<String,Object>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(rmap);
        return r;
    }
    /**
     * 报警处置数据统计和图表
     * @return
     */
    @RequestMapping(value="/getAlarmHandCount",method=RequestMethod.GET)
    public R getAlarmHandCount(@RequestParam(value = "startTime", required = false) String sTime,
                               @RequestParam(value = "endTime", required = false) String eTime,
                               @RequestParam(value = "eName", required = false) String eName,
                               @RequestParam(value = "subPartName", required = false) String subPartName){
        LocalDate startTime = LocalDate.parse(sTime);
        LocalDate endTime = LocalDate.parse(eTime).plusDays(1);
        Map<String,Object> rmap = new HashMap<>();
        if(startTime == null || endTime == null){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("起止时间参数不能为空"));
        }
        //----处理部件类型
        List<String> epNameList = alarmDataAnalysisMapper.getEquipmentNams();
        List<String> spNameList = new ArrayList<>();
        if(StringUtils.isNotBlank(eName)){
            String[] eNames = eName.split(",");
            if(eNames != null && eNames.length>0){
                epNameList = Arrays.asList(eNames);
            }
        }
        //----处理子部件类型
        if(StringUtils.isNotBlank(subPartName)){
            String[] subPartNames = subPartName.split(",");
            if(subPartNames != null && subPartNames.length>0){
                spNameList = Arrays.asList(subPartNames);
            }
        }
        //查询数据统计
        Map<String,Object> countTotal = alarmDataAnalysisMapper.getAlarmHandCount(epNameList,spNameList,startTime,endTime);
        //查询图表数据
        List<AlarmHandTopVo> topList = alarmDataAnalysisMapper.getAlarmHandTop(epNameList,spNameList,startTime,endTime);

        rmap.put("countTotal",countTotal);
        rmap.put("topList",topList);
        R<Map<String,Object>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(rmap);
        return r;
    }
    /**
     * rtmc数据分析：班组平均恢复时长数据统计getTeamWorkTime
     */
    @RequestMapping(value="/getRecoveryCountByTeam",method=RequestMethod.GET)
    public R getRecoveryCountByTeam(@RequestParam(value = "startTime", required = false) String sTime,
                                    @RequestParam(value = "endTime", required = false) String eTime,
                                    @RequestParam(value = "type", required = false) String type){
        LocalDateTime startTime = null;
        LocalDateTime endTime = null;
        try {
            startTime = LocalDateTime.parse(sTime+"T00:00:00");
            endTime = LocalDateTime.parse(eTime+"T23:59:59");
        }catch (Exception e){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("起止时间参数不正确"));
        }

        if(startTime == null || endTime == null){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("起止时间参数不能为空"));
        }
        //trmc
        List<String> epNameList = null;
        if(StringUtils.isNotBlank(type)){
            if("rtmc".equals(type)){
                epNameList = alarmDataAnalysisMapper.getEquipmentNams();
            }else if("rtem".equals(type)){
                epNameList = alarmDataAnalysisMapper.getRtemEquipmentNams();
            }else{
                throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("类型参数错误，只能传入rtmc或rtem"));
            }
        }
        //查询报警数据
        List<AlarmLog> alarmLogList = alarmDataAnalysisMapper.getAlarmLogByTime(startTime,endTime,epNameList);
        //查询班组数据
        List<TeamChangeLogVo> teamLogList = systemRpcClient.getTeamWorkTime(startTime,endTime);
        //返回的班组数据map
        Map<String, MttrAnalysisVo> myMap = new HashMap<>();
        Set<String> teamNames = new HashSet<>();
        MttrAnalysisVo maVo = null;
        if(alarmLogList.size()>0){
            teamNames.add("total");
            DecimalFormat df = new DecimalFormat("#.####");//保留四位小数
            for (AlarmLog alarmLog : alarmLogList){
                if(teamLogList.size()>0){
                    for (TeamChangeLogVo tclvo:teamLogList){
                        if(StringUtils.isNotBlank(tclvo.getTeamName())){
                            teamNames.add(tclvo.getTeamName());
                            Long second = 0L;
                            //根据时间进行判断分割
                            if(alarmLog.getCreateTime().isBefore(tclvo.getStartTime())
                                    && alarmLog.getRecoveryTime().isAfter(tclvo.getEndTime())){//班组时间在中间
                                second = Duration.between(tclvo.getStartTime(), tclvo.getEndTime()).getSeconds();
                            }else if(alarmLog.getCreateTime().isAfter(tclvo.getStartTime())
                                    && alarmLog.getRecoveryTime().isBefore(tclvo.getEndTime())){//班组时间在两边
                                second = Duration.between(alarmLog.getCreateTime(), alarmLog.getRecoveryTime()).getSeconds();
                            }else if(alarmLog.getCreateTime().isBefore(tclvo.getStartTime())
                                    && alarmLog.getRecoveryTime().isBefore(tclvo.getEndTime())){//班组开始时间在中间
                                second = Duration.between(tclvo.getStartTime(), alarmLog.getRecoveryTime()).getSeconds();
                            }else if(alarmLog.getCreateTime().isAfter(tclvo.getStartTime())
                                    && alarmLog.getRecoveryTime().isAfter(tclvo.getEndTime())){//班组结束时间在中间
                                second = Duration.between(alarmLog.getCreateTime(), tclvo.getEndTime()).getSeconds();
                            }
                            //如果计算时间>0，则证明需要进行一次统计数据+1
                            if(second>0){
                                if(!myMap.containsKey(tclvo.getTeamName())){
                                    maVo = new MttrAnalysisVo();
                                }else{
                                    maVo = myMap.get(tclvo.getTeamName());
                                }
                                maVo.setTeamName(tclvo.getTeamName());
                                maVo.setCount(maVo.getCount()+1);
                                maVo.setRecoverySecond(maVo.getRecoverySecond()==null?second:(maVo.getRecoverySecond() + second));
                                myMap.put(tclvo.getTeamName(),maVo);//按照班组名称放到map
                            }
                        }
                    }
                }
                //处理总数
                if(!myMap.containsKey("total")){
                    maVo = new MttrAnalysisVo();
                }else{
                    maVo = myMap.get("total");
                }
                maVo.setTeamName("total");
                maVo.setCount(maVo.getCount()+1);
                maVo.setRecoverySecond(maVo.getRecoverySecond()==null?
                        alarmLog.getRecoverySecond():(maVo.getRecoverySecond()+alarmLog.getRecoverySecond()));
                myMap.put("total",maVo);
            }
            //计算平均值
            for (String teamName:teamNames){
                if(myMap.containsKey(teamName)){
                    MttrAnalysisVo ma = myMap.get(teamName);
                    ma.setAvgRecoverySecond(new BigDecimal(ma.getRecoverySecond())
                            .divide(new BigDecimal(ma.getCount()), 4, RoundingMode.HALF_UP).toString());
                }
            }
        }
        R<Map<String,MttrAnalysisVo>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(myMap);
        return r;
    }


    /**
     * 导出小停机数据
     */
    @SuppressWarnings("unchecked")
    @ResponseBody
    @RequestMapping(value = "/exportDownData",method = RequestMethod.GET)
    public void exportUserData(HttpServletRequest request, HttpServletResponse response,
                               @RequestParam(value = "startTime", required = false) String sTime,
                               @RequestParam(value = "endTime", required = false) String eTime) throws Exception {
        LocalDateTime startTime = null;
        LocalDateTime endTime = null;
        if(StringUtils.isNotBlank(sTime)){
            startTime = LocalDateTime.parse(sTime+"T00:00:00");
        }
        if(StringUtils.isNotBlank(eTime)){
            endTime = LocalDateTime.parse(eTime+"T23:59:59");
        }
        System.out.println("开始导出小停机数据");
        //根据条件查询需要导出的数据
        List<ExtruderData> edList = alarmDataAnalysisMapper.getExtruderDataForExport(startTime,endTime);

        //开始设置文件格式
        String fileName = "小停机数据";
        //定义一个map集合 由于存取excel表格需要展示的数据信息
        LinkedHashMap<String, List<?>> map = new LinkedHashMap<String, List<?>>();
        //开始导出数据到Excel
        List<String[]> fieldNames = new ArrayList<String[]>();//要导出的实体属性
        //打印的excel表格 列名
        Map<String, String[]> moreColumns = new LinkedHashMap<String, String[]>();
        moreColumns.put("序号", new String[]{"序号"});//导出的excel中自动生成，不和任何属性对应
        map.put(fileName, edList);//设置文件名和文件内容
        fieldNames.add(extruderDataExcelName);//属性名字必须来自实体
        for (int i = 0; i < extruderDataExcelTitle.length; i++) {
            moreColumns.put(extruderDataExcelTitle[i], new String[]{extruderDataExcelName[i]});//名字1（自取）--->属性1
        }
        ExcelUtil.ExcelExportData setInfo = new ExcelUtil.ExcelExportData();
        setInfo.setDataMap(map);
        setInfo.setFieldNames(fieldNames);
        setInfo.setTitles(new String[] {fileName});
        //excel表格头部加入查询数据的日期起始值,电话,可以拼接其他的
        setInfo.setExportExcelDate("数据导出时间："+ new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()) );//设置导出日期
        setInfo.setMoreColumns(moreColumns);
        FileDownloadUtils.exportFile(request,response, setInfo, fileName);
        System.out.println("导出数据成功");

    }
    //用户数据 导出表格表头
    public static  String [] extruderDataExcelTitle=new String []{
            "开始时间"
            ,"结束时间"
            ,"时长（秒）"
    };
    public static  String [] extruderDataExcelName=new String []{
            "startTime","endTime","seconds"
    };

}
