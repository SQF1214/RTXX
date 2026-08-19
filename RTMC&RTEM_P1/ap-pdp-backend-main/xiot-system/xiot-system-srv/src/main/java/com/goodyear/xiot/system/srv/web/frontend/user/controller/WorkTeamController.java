package com.goodyear.xiot.system.srv.web.frontend.user.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.controller.BaseController;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.system.srv.entity.TeamChangeLog;
import com.goodyear.xiot.system.srv.entity.WorkTeam;
import com.goodyear.xiot.system.srv.entity.WorkTeamUser;
import com.goodyear.xiot.system.srv.mapper.system.TeamChangeLogMapper;
import com.goodyear.xiot.system.srv.mapper.system.WorkTeamMapper;
import com.goodyear.xiot.system.srv.mapper.system.WorkTeamUserMapper;
import com.goodyear.xiot.system.srv.service.TeamChangeLogService;
import com.goodyear.xiot.system.srv.service.WorkTeamService;
import com.goodyear.xiot.system.srv.service.WorkTeamUserService;
import com.goodyear.xiot.system.srv.service.XiotSystemUserService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * <p>
 * 工作班组和相关切换日志表 前端控制器
 * </p>
 *
 */
@Validated
@Slf4j
@RestController
@RequestMapping("/system/workTeam")
public class WorkTeamController extends BaseController {

    @Autowired // NOSONAR
    private WorkTeamService workTeamService;
    @Autowired // NOSONAR
    private TeamChangeLogService teamChangeLogService;
    @Resource
    private WorkTeamMapper workTeamMapper;
    @Resource
    private TeamChangeLogMapper teamChangeLogMapper;
    @Autowired // NOSONAR
    private XiotSystemUserService userService;
    @Resource
    private WorkTeamUserMapper workTeamUserMapper;
    @Autowired // NOSONAR
    private WorkTeamUserService teamUserService;

    /**
     * 新增或修改班组信息
     */
//    @OperatorLog(operation = "添加报警配置", operatorType = OperatorType.ALARM_CONFIGURATION, isBusiness = true)
    @OperatorLog(operation = "新增或修改班组信息", operatorType = OperatorType.SYSTEM)
    @PostMapping("/add")
    public R add(@Valid @RequestBody WorkTeam workTeam) {
        //参数判断
        if(StringUtils.isBlank(workTeam.getTeamName())){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("班组名称不能为空"));
        }
        workTeam.setUpdateTime(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
        if(workTeam.getId() == null){//新增
            //查询是否存在班组
            WorkTeam wt = workTeamMapper.getTeamByName(workTeam.getTeamName());
            if(wt != null ){ //新增
                throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("班组已存在"));
            }
            workTeam.setCreateTime(LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
            workTeamService.save(workTeam);
        }else{//修改
            //查询要修改的班组是否存在
            WorkTeam wtByid = workTeamService.getById(workTeam.getId());
            if(wtByid==null){
                throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("需要修改的班组不存在"));
            }
            workTeam.setCreateTime(wtByid.getCreateTime());
            //查询修改数据是否重复
            WorkTeam wt = workTeamMapper.getOtherTeamByName(workTeam);
            if(wt != null ){ //新增
                throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("班组已存在"));
            }
            workTeamService.updateById(workTeam);
        }
        return new R(workTeam);
    }

    @OperatorLog(operation = "删除班组信息", operatorType = OperatorType.SYSTEM)
    @GetMapping("/delete/{id}")
    public R deleteById(@PathVariable Integer id) {
        //查询班组下是否有人
        if(id ==null || id<=0){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("请求参数错误"));
        }
        int total = workTeamUserMapper.countUserByTeamId(id);
        if(total>0){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("班组内还存在用户"));
        }else{
            workTeamService.removeById(id);
            R r = new R();
            r.setCode(R.SUCCESS);
            return r;
        }
    }

    /**
     * 分页查询班组信息
     * @param search
     * @param current
     * @param size
     * @return
     */
    @RequestMapping(value = "/page", method = {RequestMethod.POST})
    public R<Page<WorkTeam>> page(@RequestParam(value = "search",required = false) String search,
                                        @RequestParam(value = "current", defaultValue = "0") Long current,
                                        @RequestParam(value = "size", defaultValue = "10") Long size) {

        Page<WorkTeam> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);
        page = workTeamService.pageByData(page,search);
        return new R<>(page);
    }

    /**
     * 切换班组
     */
    @OperatorLog(operation = "切换班组", operatorType = OperatorType.DATA_CONFIGURATION, isBusiness = true)
    @PostMapping("/change")
    public R change(@Valid @RequestBody WorkTeam workTeam) {
        //参数判断
        if(workTeam.getId()==null){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("班组ID不能为空"));
        }
        //查询当前新的班组
        workTeam = workTeamService.getById(workTeam.getId());
        if(workTeam==null){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("班组不存在，请检查"));
        }
        //当前时间，作为新纪录的创建时间和上个班组的更换时间
        LocalDateTime ldt = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);;
        //查询上一个班组
        TeamChangeLog lastTcl = teamChangeLogMapper.getLatestLog();
        //新增一个最新的日志记录
        TeamChangeLog tcl = new TeamChangeLog();
        tcl.setStartTime(ldt);
        tcl.setTeamId(workTeam.getId());
        if(lastTcl != null){//有历史记录，将结束时间给上一条记录
            lastTcl.setEndTime(ldt);
            teamChangeLogService.updateById(lastTcl);
            tcl.setLaseTeamId(lastTcl.getTeamId());
            tcl.setLaseTeamChangeId(lastTcl.getId());
        }
        teamChangeLogService.save(tcl);
        return new R(tcl);
    }

    /**
     * 查询当前班组更换记录信息
     */
    @GetMapping("/getLatestLog")
    public R getLatestLog() {
        Map<String,Object> reMap = new HashMap<>();
        //查询最新的班组更换记录
        TeamChangeLog lastTcl = teamChangeLogMapper.getLatestLog();
        reMap.put("teamChangeLog",lastTcl);
        if(lastTcl != null){
            reMap.put("team",workTeamService.getById(lastTcl.getTeamId()));
            //查询班组人员信息
            List<WorkTeamUser> users = workTeamUserMapper.listUserByTeamId(lastTcl.getTeamId());
            if(users !=null && users.size()>0){
                for (WorkTeamUser teamUser:users){
                    if("1".equals(teamUser.getIsAdmin())){
                        reMap.put("adminUser",teamUser);
                        break;
                    }
                }
            }
            reMap.put("users",users);
            //上次切换班组信息
            if(lastTcl.getLaseTeamChangeId() != null){
                reMap.put("lastTeam",workTeamService.getById(lastTcl.getLaseTeamId()));
            }else{
                reMap.put("lastTeam",lastTcl);
            }
        }else{
            reMap.put("team",lastTcl);
            reMap.put("lastTeam",lastTcl);
            reMap.put("adminUser",null);
        }
        return new R(reMap);
    }
    /**
     * 新增或修改班组人员
     */
    @OperatorLog(operation = "新增或修改班组人员", operatorType = OperatorType.SYSTEM)
    @PostMapping("/teamUser/addOrUpdateTeamUser")
    public R addOrUpdateTeamUser(@Valid @RequestBody WorkTeamUser temUser) {
        //参数判断
        if(temUser.getUserId()==null || temUser.getTeamId()==null || StringUtils.isBlank(temUser.getIsAdmin())){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("参数错误，请检查参数"));
        }
        if(temUser.getId() == null){//新增
            //查询该用户是否已存在
            int total = workTeamUserMapper.countByTeamAndUser(temUser);
            if(total>0){
                throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("用户已存在"));
            }
            //判断班组长是否已存在
            if("1".equals(temUser.getIsAdmin())){
                if(workTeamUserMapper.countByAdmin(temUser)>0){//存在则进行切换
                    workTeamUserMapper.cansulTeamAdmin(temUser);
                }
            }
            teamUserService.save(temUser);
        }else{//修改
            //查询修改数据是否重复
            int total = workTeamUserMapper.countOtherByTeamAndUser(temUser);
            if(total > 0 ){
                throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("用户已存在"));
            }
            //判断班组长是否已存在
            if("1".equals(temUser.getIsAdmin())){
                if(workTeamUserMapper.countByAdmin(temUser)>0){//存在则进行切换
                    workTeamUserMapper.cansulTeamAdmin(temUser);
                }
            }
            teamUserService.updateById(temUser);
        }
        return new R(temUser);
    }

    @OperatorLog(operation = "删除班组人员信息", operatorType = OperatorType.SYSTEM)
    @GetMapping("/teamUser/delete/{id}")
    public R deleteTeamUserById(@PathVariable Integer id) {
        teamUserService.removeById(id);
        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }
    /**
     * 分页查询班组人员列表
     */
    @RequestMapping(value = "/teamUser/page", method = RequestMethod.POST)
    public R<Page<WorkTeamUser>> selectPage(@Valid @RequestBody WorkTeamUser temUser,
                                  @RequestParam(value = "current", defaultValue = "0") Long current,
                                  @RequestParam(value = "size", defaultValue = "10") Long size) {

        Page<WorkTeamUser> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);
        page = teamUserService.selectPage(page, temUser);
        return new R<>(page);
    }

    @OperatorLog(operation = "切换班组长", operatorType = OperatorType.SYSTEM)
    @PostMapping("/teamUser/changeAdmin")
    public R changeAdmin(@Valid @RequestBody WorkTeamUser temUser) {
        if(temUser.getUserId()==null || temUser.getTeamId()==null){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("参数错误，请检查参数"));
        }
        //查询用户是否存在
        int total = workTeamUserMapper.countByTeamAndUser(temUser);
        if(total<1){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ERR.setMsg("班组内不存在此用户"));
        }
        workTeamUserMapper.cansulTeamAdmin(temUser);//取消所有
        workTeamUserMapper.setAdminByTeam(temUser);//设置当前
        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

}
