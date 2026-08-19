package com.goodyear.xiot.system.srv.web.frontend.user.controller;

import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.excelutil.ExcelUtil;
import com.goodyear.xiot.base.utils.excelutil.FileDownloadUtils;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.system.srv.mapper.system.OperationPanelLogMapper;
import com.goodyear.xiot.system.srv.mapper.system.UserActiveMapper;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 用户活跃度控制器 控制器
 *
 * @author SPF
 * @since 2021-12-02
 */
@Transactional
@Slf4j
@RestController
@RequestMapping("/log/UserActive")
public class UserActiveController extends SystemBaseController {

    @Resource
    private UserActiveMapper userActiveMapper;
    @Resource
    private OperationPanelLogMapper operationPanelLogMapper;
    @RequestMapping(value = "/listMetrics", method = RequestMethod.GET)
    public R listMetrics(@RequestParam(value = "roleType", required = false) String roleType,
                         @RequestParam(value = "startTime", required = false) String sTime,
                         @RequestParam(value = "endTime", required = false) String eTime) {
        LocalDate startTime = LocalDate.parse(sTime);
        LocalDate endTime = LocalDate.parse(eTime).plusDays(1);
        Map<String, Object> rmap = new HashMap<>();
        if (startTime == null || endTime == null) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("起止时间参数不能为空"));
        }
        long daysBetween = ChronoUnit.DAYS.between(startTime, endTime);
        if (daysBetween == 0) {
            daysBetween = 1;
        } else if (daysBetween < 0) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("开始时间不能大于结束时间"));
        }
        LocalDate newStartData = startTime.minusDays(daysBetween);
        LocalDate newEndData = endTime.minusDays(daysBetween);

        //活跃用户数
        int activeUser = userActiveMapper.getAvticceUser(startTime, endTime, roleType);
        int newActiveUser = userActiveMapper.getAvticceUser(newStartData, newEndData, roleType);
        //活跃用户数环比
        String activeUserGrowthRate = calculateGrowthRate(activeUser, newActiveUser);
        rmap.put("activeUser", activeUser);//活跃用户数
        rmap.put("activeUserGrowthRate", activeUserGrowthRate);//活跃用户数环比

        //登录次数
        int login = userActiveMapper.loginCount(startTime, endTime, roleType);
        int newLogin = userActiveMapper.loginCount(newStartData, newEndData, roleType);
        String loginGrowthRate = calculateGrowthRate(login, newLogin);
        rmap.put("login", login);
        rmap.put("loginGrowthRate", loginGrowthRate);

        //登出次数
        int loginOut = userActiveMapper.loginOutCount(startTime, endTime, roleType);
        int newLoginOut = userActiveMapper.loginOutCount(newStartData, newEndData, roleType);
        String loginOutGrowthRate = calculateGrowthRate(loginOut, newLoginOut);
        rmap.put("loginOut", loginOut);
        rmap.put("loginOutGrowthRate", loginOutGrowthRate);

        // 修改：登出率改为活跃用户/总用户
        int totalUser = userActiveMapper.getTotalUserCount(roleType); // 需要新增方法获取总用户数

        // 当前时间段活跃用户占比 = 活跃用户数 / 总用户数 × 100%
        String activeUserRate = "0";
        String activeUserRateYOY = "0";
        DecimalFormat df = new DecimalFormat("#.00");
        if (totalUser > 0) {
            double rate = activeUser * 100.0 / totalUser;
            activeUserRate = df.format(rate);
            //活跃用户占比环比
            double newrate = newActiveUser * 100.0 / totalUser;
            activeUserRateYOY = calculateGrowthRate(rate, newrate);
        }
        rmap.put("activeUserRate", activeUserRate); // 活跃用户占比
        rmap.put("activeUserRateYOY", activeUserRateYOY);
        R<Map<String, Object>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(rmap);
        return r;
    }
//    @RequestMapping(value = "/listMetrics", method = RequestMethod.GET)
//    //@OperatorLog(operation = "关键指标", operatorType = OperatorType.SYSTEM)
//    public R listMetrics(@RequestParam(value = "roleType", required = false) String roleType,
//                         @RequestParam(value = "startTime", required = false) String sTime,
//                         @RequestParam(value = "endTime", required = false) String eTime) {
//        LocalDate startTime = LocalDate.parse(sTime);
//        LocalDate endTime = LocalDate.parse(eTime).plusDays(1);
//        Map<String, Object> rmap = new HashMap<>();
//        if (startTime == null || endTime == null) {
//            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("起止时间参数不能为空"));
//        }
//        long daysBetween = ChronoUnit.DAYS.between(startTime, endTime);
//        if (daysBetween == 0) {
//            daysBetween = 1;
//        } else if (daysBetween < 0) {
//            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("开始时间不能大于结束时间"));
//        }
//        LocalDate newStartData = startTime.minusDays(daysBetween);
//        LocalDate newEndData = endTime.minusDays(daysBetween);
//        //活跃用户数
//        int activeUser = userActiveMapper.getAvticceUser(startTime, endTime, roleType);
//        int newActiveUser = userActiveMapper.getAvticceUser(newStartData, newEndData, roleType);
//        //活跃用户数环比
//        String activeUserGrowthRate = calculateGrowthRate(activeUser, newActiveUser);
//        rmap.put("activeUser", activeUser);//活跃用户数
//        rmap.put("activeUserGrowthRate", activeUserGrowthRate);//活跃用户数环比
//        //登录次数
//        int login = userActiveMapper.loginCount(startTime, endTime, roleType);
//        int newLogin = userActiveMapper.loginCount(newStartData, newEndData, roleType);
//        String loginGrowthRate = calculateGrowthRate(login, newLogin);
//        rmap.put("login", login);
//        rmap.put("loginGrowthRate", loginGrowthRate);
//        //登出次数
//        int loginOut = userActiveMapper.loginOutCount(startTime, endTime, roleType);
//        int newLoginOut = userActiveMapper.loginOutCount(newStartData, newEndData, roleType);
//        String loginOutGrowthRate = calculateGrowthRate(loginOut, newLoginOut);
//        rmap.put("loginOut", loginOut);
//        rmap.put("loginOutGrowthRate", loginOutGrowthRate);
//        //登出率
//        String loginOutRate = "0";
//        String newLoginOutRate = "0";
//        DecimalFormat df = new DecimalFormat("#.00");
//        if (login > 0) {
//            double rate = loginOut * 100.0 / login;
//            loginOutRate = df.format(rate);
//        }
//        rmap.put("loginOutRate", loginOutRate);
//        //计算登出率环比=
//        if (newLogin > 0) {
//            double rate = newLoginOut * 100.0 / newLogin;
//            newLoginOutRate = df.format(rate);
//        }
//        if (Double.parseDouble(newLoginOutRate) > 0) {
//            double rate = ((Double.parseDouble(loginOutRate) - Double.parseDouble(newLoginOutRate)) * 100.0) / Double.parseDouble(newLoginOutRate);
//            rmap.put("loginOutRateGrowthRate", df.format(rate));
//        } else {
//            rmap.put("loginOutRateGrowthRate", "0");
//        }
//        R<Map<String, Object>> r = new R<>();
//        r.setCode(R.SUCCESS);
//        r.setData(rmap);
//        return r;
//    }

    @RequestMapping(value = "/avtiveUserTop", method = RequestMethod.GET)
    // @OperatorLog(operation = "活跃用户top10", operatorType = OperatorType.SYSTEM)
    public R avtiveUserTop(@RequestParam(value = "roleType", required = false) String roleType,
                           @RequestParam(value = "startTime", required = false) String sTime,
                           @RequestParam(value = "endTime", required = false) String eTime) {
        LocalDate startTime = LocalDate.parse(sTime);
        LocalDate endTime = LocalDate.parse(eTime).plusDays(1);
        if (startTime == null || endTime == null) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("起止时间参数不能为空"));
        }
        List<Map<String, Object>> rl = userActiveMapper.getAvtiveUserTop(startTime, endTime, roleType);
        List<String> userIdList = new ArrayList<>();
        if (rl.size() > 0) {
            for (Map<String, Object> map : rl) {
                userIdList.add(map.get("userId").toString());
            }
            List<Map<String, String>> roleslist = userActiveMapper.getRoleListByUserIdList(userIdList);
            Map<String, String> roleMap = new HashMap<>();
            if (roleslist.size() > 0) {
                for (Map<String, String> map : roleslist) {
                    roleMap.put(map.get("userId"), map.get("roles"));
                }
            }
            List<Map<String, Object>> rlist = new ArrayList<>();
            for (Map<String, Object> map : rl) {
                Long key = Long.parseLong(map.get("userId").toString());
                if ((roleMap.containsKey(key) //NOSONAR
                        && roleMap.get(key).contains("rtem")) //NOSONAR
                        && roleMap.get(key).contains("rtmc")) { //NOSONAR
                    map.put("userType", "RTEM/RTMC");
                } else if (roleMap.containsKey(key) && roleMap.get(key).contains("rtem")) { //NOSONAR
                    map.put("userType", "RTEM");
                } else if (roleMap.containsKey(key) && roleMap.get(key).contains("rtmc")) { //NOSONAR
                    map.put("userType", "RTMC");
                }
                rlist.add(map);
            }
            R<List<Map<String, Object>>> r = new R<>();
            r.setCode(R.SUCCESS);
            r.setData(rlist);
            return r;
        }else {
            R<List<Map<String, Object>>> r = new R<>();
            r.setCode(R.SUCCESS);
            r.setData(null);
            return r;
        }
    }

    @RequestMapping(value = "/loginDistribution", method = RequestMethod.GET)
    // @OperatorLog(operation = "用户登录分布", operatorType = OperatorType.SYSTEM)
    public R<List<Map<String, String>>> loginCountByRolePrefix(@RequestParam("startTime") String sTime,
                                                               @RequestParam("endTime") String eTime) {
        LocalDate startTime = LocalDate.parse(sTime);
        LocalDate endTime = LocalDate.parse(eTime).plusDays(1);

        // 分别查询RTMC和RTEM的登录分布数据
        List<Map<String, String>> rtmcData = userActiveMapper.loginCountByRtmcRole(startTime, endTime);
        List<Map<String, String>> rtemData = userActiveMapper.loginCountByRtemRole(startTime, endTime);
        // 合并数据
        List<Map<String, String>> result = new ArrayList<>();
        result.addAll(rtmcData);
        result.addAll(rtemData);
        R<List<Map<String, String>>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(result); // 返回合并后的列表
        return r;
    }



    /**
     * 获取近30天登录分布（柱状图）
     */
    @RequestMapping(value = "/loginDistributionLast30Days", method = RequestMethod.GET)
    // @OperatorLog(operation = "近30天登录分布", operatorType = OperatorType.SYSTEM)
    public R<List<Map<String, Object>>> loginDistributionLast30Days() {

        LocalDate today = LocalDate.now();
        LocalDate endDate = today.plusDays(1); // 包含今天的23:59:59
        LocalDate startDate = endDate.minusDays(30); // 精确30天

        // 使用单个查询获取所有数据
        List<Map<String, Object>> rawData = userActiveMapper.loginCountLast30Days(startDate,today);

        // 将数据转换为前端所需的格式
        Map<String, Map<String, Object>> dailyDataMap = new LinkedHashMap<>();

        // 初始化所有日期，确保即使没有数据也存在
        for (int i = 0; i < 30; i++) {
            LocalDate date = startDate.plusDays(i);
            Map<String, Object> dailyData = new HashMap<>();
            dailyData.put("date", date.toString());
            dailyData.put("rtmcCount", 0);
            dailyData.put("rtemCount", 0);
            dailyDataMap.put(date.toString(), dailyData);
        }

        // 填充查询到的数据
        for (Map<String, Object> item : rawData) {
            String loginDate = (String) item.get("loginDate");
            String roleType = (String) item.get("roleType");
            long total = (long) item.get("total");

            if (dailyDataMap.containsKey(loginDate)) {
                Map<String, Object> dailyData = dailyDataMap.get(loginDate);
                if ("rtmc".equalsIgnoreCase(roleType)) {
                    dailyData.put("rtmcCount", total);
                } else if ("rtem".equalsIgnoreCase(roleType)) {
                    dailyData.put("rtemCount", total);
                }
            }
        }

        // 转换为列表并返回
        List<Map<String, Object>> result = new ArrayList<>(dailyDataMap.values());

        R<List<Map<String, Object>>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(result);
        return r;
    }

    /**
     * 获取模块访问频次统计（Top 10）
     *
     * @param sTime 开始时间
     * @param eTime 结束时间
     * @return 包含Top 10数据的R对象
     */
    @GetMapping("/countByPanelTop10")
    // @OperatorLog(operation = "模块访问频次统计Top10", operatorType = OperatorType.SYSTEM)
    public R<List<Map<String, Object>>> countByPanelTop10(@RequestParam(value = "roleType", required = false) String roleType,
            @RequestParam("startTime") String sTime,
                                                          @RequestParam("endTime") String eTime) {
        // 修改为使用 LocalDate
        LocalDate startTime = LocalDate.parse(sTime);
        LocalDate endTime = LocalDate.parse(eTime).plusDays(1);

        List<Map<String, Object>> top10Data = operationPanelLogMapper.countByPanel(startTime, endTime,roleType);

        R<List<Map<String, Object>>> r = new R<>();
        r.setCode(R.SUCCESS);
        r.setData(top10Data);
        return r;
    }

    /**
     * 计算环比保留两位小数
     *
     * @param current
     * @param previous
     * @return
     */
    public static String calculateGrowthRate(double current, double previous) {
        if (previous == 0) {
            return "0.00"; // 避免除零错误
        }
        double rate = ((current - previous) * 100.0) / previous;
        DecimalFormat df = new DecimalFormat("#.00");
        return df.format(rate);
    }

}
