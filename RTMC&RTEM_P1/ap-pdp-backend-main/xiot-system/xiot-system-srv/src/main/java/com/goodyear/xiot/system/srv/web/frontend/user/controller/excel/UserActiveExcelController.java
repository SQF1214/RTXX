package com.goodyear.xiot.system.srv.web.frontend.user.controller.excel;

import cn.hutool.poi.excel.ExcelUtil;
import cn.hutool.poi.excel.ExcelWriter;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.srv.mapper.system.OperationPanelLogMapper;
import com.goodyear.xiot.system.srv.mapper.system.UserActiveMapper;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Sheet;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.Serializable;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 用户活跃度控制器 控制器
 *
 * @author SPF
 * @since 2021-12-02
 */
@Transactional
@Slf4j
@RestController
@RequestMapping("/log/UserActive/expert")
public class UserActiveExcelController extends SystemBaseController {

    @Resource
    private UserActiveMapper userActiveMapper;
    @Resource
    private OperationPanelLogMapper operationPanelLogMapper;

    @ResponseBody
    @RequestMapping(value = "/exportActiveUserData", method = RequestMethod.GET)
    public void exportActiveUserData(HttpServletRequest request, HttpServletResponse response,
                                     @RequestParam(value = "startTime", required = false) String sTime,
                                     @RequestParam(value = "endTime", required = false) String eTime,
                                     @RequestParam(value = "roleType", required = false) String roleType) throws Exception {

        LocalDate startTime = LocalDate.parse(sTime);
        LocalDate endTime = LocalDate.parse(eTime).plusDays(1);
        if (startTime == null || endTime == null) {
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("起止时间参数不能为空"));
        }

        List<Map<String, Object>> rl = userActiveMapper.getAvtiveUserTopNo10(startTime, endTime, roleType);
        List<String> userIdList = new ArrayList<>();
        if (rl.size() > 0) {
            for (Map<String, Object> map : rl) {
                userIdList.add(map.get("userId").toString());
            }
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

        List<ActiveUserVo> userList = new ArrayList<>();
        for (Map<String, Object> rowMap : rlist) {
            ActiveUserVo vo = new ActiveUserVo();
            if (rowMap.get("total") != null) {
                vo.setTotal(((Number) rowMap.get("total")).longValue());
            }
            if (rowMap.get("userType") != null) {
                vo.setUserType((String) rowMap.get("userType"));
            }
            if (rowMap.get("userName") != null) {
                vo.setUserName((String) rowMap.get("userName"));
            }
            userList.add(vo);
        }

        // 添加总计行
        Long totalCount = calculateTotal(userList);
        ActiveUserVo totalRow = new ActiveUserVo();
        totalRow.setTotal(totalCount);
        totalRow.setUserName("总计");
        userList.add(totalRow);

        // 设置响应头
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String formattedStartTime = sTime.replace('-', '/');
        String formattedEndTime = eTime.replace('-', '/');
        String fileName = URLEncoder.encode("活跃用户列表", "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

        // --- Hutool 导出逻辑 ---
        try (ExcelWriter writer = ExcelUtil.getWriter(true)) {
            // 第一行：写入并合并标题
            String timeTitle = formattedStartTime + "-" + formattedEndTime;
            writer.writeRow(Collections.singletonList(timeTitle));
            writer.merge(0, 0, 0, 2, timeTitle, false);

            // 第二行：手动写入表头
            List<String> headers = Arrays.asList("用户域", "用户名", "总次数");
            writer.writeRow(headers);

            // 将数据列表转换为 Hutool 需要的 List<List<Object>> 格式
            List<List<? extends Serializable>> dataAsListOfLists = userList.stream()
                    .map(vo -> Arrays.asList(vo.getUserType(), vo.getUserName(), vo.getTotal()))
                    .collect(Collectors.toList());

            // 写入数据
            writer.write(dataAsListOfLists);

            // 关键修正: 手动遍历列并设置自适应宽度
            for (int i = 0; i < headers.size(); i++) {
                writer.autoSizeColumn(i, true);
            }

            writer.flush(response.getOutputStream());
        } catch (IOException e) {
            throw new RuntimeException("Excel 导出失败", e);
        }
    }
    private static final Map<String, String> PANEL_NAME_MAP = new HashMap<String, String>() {{ //NOSONAR
        put("currentAlert", "当前报警"); //NOSONAR
        put("historyAlert", "历史报警"); //NOSONAR
        put("ext", "挤出机主页"); //NOSONAR
        put("mix", "密炼机主页"); //NOSONAR
        put("RTMC", "设备分析"); //NOSONAR
        put("RTEM", "能耗分析"); //NOSONAR
        put("analyse", "报警分析"); //NOSONAR
        put("alertConfig", "报警配置"); //NOSONAR
        put("dataConfig", "数据配置"); //NOSONAR
        put("system", "系统管理"); //NOSONAR
        put("noticeConfig", "报警通知配置"); //NOSONAR
    }}; //NOSONAR
    @GetMapping("/exportCountByPanel")
    public void exportCountByPanelWithPoi(@RequestParam("startTime") String sTime,
                                          @RequestParam("endTime") String eTime,
                                          @RequestParam(value = "roleType", required = false) String roleType,
                                          HttpServletResponse response) throws IOException {

        LocalDate startTime = LocalDate.parse(sTime);
        LocalDate endTime = LocalDate.parse(eTime).plusDays(1);
        List<Map<String, Object>> maps = operationPanelLogMapper.countByPanelAndUser(startTime, endTime, roleType);

        Set<String> panelNames = maps.stream()
                .map(map -> (String) map.get("panel"))
                .collect(Collectors.toSet());

        Map<String, List<Object>> restructuredData = new LinkedHashMap<>();
        for (Map<String, Object> rowMap : maps) {
            String userName = (String) rowMap.get("user_name");
            String panel = (String) rowMap.get("panel");
            Long total = ((Number) rowMap.get("total")).longValue();

            if (!restructuredData.containsKey(userName)) {
                List<Object> userRow = new ArrayList<>();
                userRow.add(userName);
                for (int i = 0; i < panelNames.size(); i++) {
                    userRow.add(0L);
                }
                restructuredData.put(userName, userRow);
            }
            int panelIndex = new ArrayList<>(panelNames).indexOf(panel);
            if (panelIndex != -1) {
                restructuredData.get(userName).set(panelIndex + 1, total);
            }
        }

        List<Object> totalRow = new ArrayList<>();
        totalRow.add("总计");
        for (String panel : panelNames) {
            long panelTotal = restructuredData.values().stream()
                    .mapToLong(userRow -> {
                        int panelIndex = new ArrayList<>(panelNames).indexOf(panel);
                        Object value = userRow.get(panelIndex + 1);
                        return value instanceof Long ? (Long) value : 0L;
                    })
                    .sum();
            totalRow.add(panelTotal);
        }

        // 构造动态表头
// 将 panelNames 中的路径映射为中文名称
        List<String> mappedPanelNames = panelNames.stream()
                .map(panel -> PANEL_NAME_MAP.getOrDefault(panel, panel)) // 如果找不到映射，返回原值
                .collect(Collectors.toList());

        List<String> head = new ArrayList<>();
        head.add("用户名");
        head.addAll(mappedPanelNames); // 添加映射后的中文名称

        // 构造数据列表
        List<List<Object>> exportData = new ArrayList<>(restructuredData.values());
        exportData.add(totalRow);

        // 设置响应头
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        String fileName = "模块访问统计.xlsx";
        String encodedFileName = URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + encodedFileName);

        // --- Hutool 导出逻辑 ---
        try (ExcelWriter writer = ExcelUtil.getWriter(true)) {
            // 添加时间表头和自适应列宽
            String formattedStartTime = sTime.replace('-', '/');
            String formattedEndTime = eTime.replace('-', '/');
            String timeTitle = formattedStartTime + "-" + formattedEndTime;
            // 获取总列数以进行合并
            int totalColumns = head.size();
            // 第一行：写入并合并标题
            writer.writeRow(Collections.singletonList(timeTitle));
            if (totalColumns > 1) {
                writer.merge(0, 0, 0, totalColumns - 1, timeTitle, false);
            }
            // 第二行：手动写入表头
            writer.writeRow(head);

            // 写入数据
            writer.write(exportData);

            // 关键修正: 针对 panel 动态列设置固定宽度
            writer.setColumnWidth(0, 15); // 设置“用户名”列的宽度
            for (int i = 1; i < totalColumns; i++) {
                writer.setColumnWidth(i, 20); // 设置所有动态 panel 列的宽度为 20
            }

            writer.flush(response.getOutputStream());
        } catch (IOException e) {
            throw new RuntimeException("Excel 导出失败", e);
        }
    }

    private static Long calculateTotal(List<ActiveUserVo> list) {
        if (list == null || list.isEmpty()) {
            return 0L;
        }
        return list.stream().mapToLong(ActiveUserVo::getTotal).sum();
    }
}