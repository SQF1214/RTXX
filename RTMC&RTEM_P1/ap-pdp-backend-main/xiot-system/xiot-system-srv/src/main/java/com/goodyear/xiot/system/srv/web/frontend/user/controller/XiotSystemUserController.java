package com.goodyear.xiot.system.srv.web.frontend.user.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.base.utils.excelutil.ExcelUtil;
import com.goodyear.xiot.base.utils.excelutil.FileDownloadUtils;
import com.goodyear.xiot.system.api.model.vo.XiotSystemRoleVo;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.system.srv.entity.XiotSystemUser;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotSystemDepartmentService;
import com.goodyear.xiot.system.srv.service.XiotSystemUserService;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.RUtils;
import com.goodyear.xiot.system.srv.web.frontend.department.entity.XiotSystemDepartment;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDepartmentVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemUserVo;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.srv.entity.XiotSystemUser;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.service.XiotSystemDepartmentService;
import com.goodyear.xiot.system.srv.service.XiotSystemUserService;
import com.goodyear.xiot.system.srv.web.frontend.base.annotation.Log;
import com.goodyear.xiot.system.srv.web.frontend.base.controller.SystemBaseController;
import com.goodyear.xiot.system.srv.web.frontend.base.utils.RUtils;
import com.goodyear.xiot.system.srv.web.frontend.department.entity.XiotSystemDepartment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 用户信息 控制器
 *
 * @author SPF
 * @since 2021-12-02
 */
@Transactional
@Slf4j
@RestController
@RequestMapping("/user/user")
public class XiotSystemUserController extends SystemBaseController {

    @Autowired // NOSONAR
    private XiotSystemUserService userService;
    @Autowired // NOSONAR
    private XiotSystemDepartmentService departmentService;

    @RequestMapping(value="/listWithDepartInfo",method=RequestMethod.GET)
    public R userList(@RequestParam(value = "deptId", required = false) Long deptId,
                      @RequestParam(value = "search", required = false) String search){
        R<List<XiotSystemUserVo>> r = new R<>();
        r.setCode(R.SUCCESS);
        List<XiotSystemUserVo> userVoList = userService.getListByDeptId(deptId,search);
        r.setData(userVoList);
        return r;
    }

    @RequestMapping(value="/detail",method=RequestMethod.GET)
    public R<XiotSystemUserVo> userInfo(@RequestParam(value = "userId",required = false)Long userId){
        if (null==userId || userId<=0){
            userId = BizContext.getUserId();
        }

        XiotSystemUserVo vo=userService.getUserDetail(userId);
        return new R(vo);
    }

    /**
     * 登出
     * @return
     */
    @RequestMapping(value="/logout",method=RequestMethod.POST)
    @OperatorLog(operation ="用户登出", operatorType = OperatorType.LOGIN_LOGOUT, isBusiness = true)
    public R<String> logout(){
        Long userId = BizContext.getUserId();
        XiotSystemUser user = userService.getById(userId);
        user.setLoginStatus(false);
        user.setLogoutTime(LocalDateTime.now());
        userService.updateById(user);
        return new R("登出成功");
    }

    /**
     * 添加用户
     * @param userVO
     * @return
     */
    @RequestMapping(value="/add",method=RequestMethod.POST)
    @OperatorLog(operation ="添加用户")
    public R addUser(@Validated @RequestBody XiotSystemUserVo userVO){
        return RUtils.checkResults(userService.addUser(userVO), RUtils.OperaType.insert);
    }

    /**
     * 更新用户
     * @param userVO
     * @return
     */
    @RequestMapping(value="/update",method=RequestMethod.POST)
    @OperatorLog(operation ="更新用户")
    public R<String> updateUser(@Validated @RequestBody XiotSystemUserVo userVO){

        return RUtils.checkResults(userService.updateUser(userVO), RUtils.OperaType.update);
    }

    /**
     * 删除用户
     * @param userId
     * @return
     */
    @RequestMapping(value="/delete",method=RequestMethod.POST)
    @OperatorLog(operation ="删除用户")
    public R<String> deleteUser(@RequestParam("userId")Long userId){

        return RUtils.checkResults(userService.deleteUserById(userId), RUtils.OperaType.delete);
    }

    /**
     * 重置密码
     * @param userIds
     * @return
     */
    @RequestMapping(value="/resetpassword",method=RequestMethod.POST)
    @OperatorLog(operation ="重置密码")
    public R<String> resetPassword(@RequestParam("ids") ArrayList<Long> userIds){
        if (userIds.size()<=0){
            throwParamException();
        }

        return RUtils.checkResults(userService.resetPasswordByIds(userIds), RUtils.OperaType.execute);
    }

    /**
     * 修改密码
     * @param password
     * @return
     */
    @RequestMapping(value="/changePassword",method=RequestMethod.POST)
    @OperatorLog(operation ="修改密码")
    public R<String> changePassword(@RequestParam("password") String password){
        userService.update(Wrappers.<XiotSystemUser>lambdaUpdate().set(XiotSystemUser::getPassword, password).eq(XiotSystemUser::getUserId, BizContext.getUserId()));
        R<String> r = new R<>();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 冻结用户
     * @param userIds
     * @return
     */
    @RequestMapping(value="/disable",method=RequestMethod.POST)
    @OperatorLog(operation ="冻结用户")
    public R<String> disableUser(@RequestParam("ids") ArrayList<Long> userIds){
        if (userIds.contains(BizContext.getUserId())){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_USER_DISABLE_SELF);
        }
        return RUtils.checkResults(userService.disableByIds(userIds), RUtils.OperaType.execute);
    }

    /**
     * 解冻用户
     * @param userIds
     * @return
     */
    @RequestMapping(value="/enable",method=RequestMethod.POST)
    @OperatorLog(operation ="解冻用户")
    public R<String> enableUser(@RequestParam("ids") ArrayList<Long> userIds){
        if (userIds.size()<=0){
            throwParamException();
        }
        return RUtils.checkResults(userService.enableByIds(
                userIds), RUtils.OperaType.execute);
    }

    /**
     * 获取某租户下的所有用户
     * @return
     */
    @RequestMapping(value="/all",method=RequestMethod.POST)
    public R<List<XiotSystemUserVo>> getAllUser(){

        List<XiotSystemUser> userList= userService.list(null);
        List<XiotSystemUserVo> userVoList= BeanCopyUtil.copyListProperties(userList,XiotSystemUserVo::new);

        R<List<XiotSystemUserVo>> r=new R<>();
        r.setCode(R.SUCCESS);
        r.setData(userVoList);

        return r;
    }
    @SuppressWarnings("unchecked")
    @ResponseBody
    @RequestMapping(value = "/exportUserData",method = RequestMethod.GET)
    public void exportUserData(HttpServletRequest request, HttpServletResponse response,
                               @RequestParam(value = "deptId", required = false) Long deptId,
                               @RequestParam(value = "search", required = false) String search) throws Exception {
        log.info("开始导出用户数据");
        //根据条件查询需要导出的数据
        List<XiotSystemUserVo> userVoList = userService.getListByDeptId(deptId,search);
        //处理数据，将role实体list中的rolename进行拼接
        if(userVoList.size()>0){
            XiotSystemUserVo userVo = null;
            for(int i=0;i<userVoList.size();i++){
                userVo = userVoList.get(i);
                StringBuffer roleNames = new StringBuffer();
                if(userVo.getRoleList().size()>0){
                    for (XiotSystemRoleVo roleVo : userVo.getRoleList()){
                        roleNames.append(roleVo.getName()).append(",");
                    }
                }
                if(userVo.getDepartmentVo()!=null){
                    userVoList.get(i).setDeptName(userVo.getDepartmentVo().getName());
                }
                userVoList.get(i).setRoleNames(roleNames.toString());
            }
        }
        //开始设置文件格式
        String fileName = "用户数据";
        //定义一个map集合 由于存取excel表格需要展示的数据信息
        LinkedHashMap<String, List<?>> map = new LinkedHashMap<String, List<?>>();
        //开始导出数据到Excel
        List<String[]> fieldNames = new ArrayList<String[]>();//要导出的实体属性
        //打印的excel表格 列名
        Map<String, String[]> moreColumns = new LinkedHashMap<String, String[]>();
        moreColumns.put("序号", new String[]{"序号"});//导出的excel中自动生成，不和任何属性对应
        map.put(fileName, userVoList);//设置文件名和文件内容
        fieldNames.add(userExcelName);//属性名字必须来自实体
        for (int i = 0; i < userExcelTitle.length; i++) {
            moreColumns.put(userExcelTitle[i], new String[]{userExcelName[i]});//名字1（自取）--->属性1
        }
        ExcelUtil.ExcelExportData setInfo = new ExcelUtil.ExcelExportData();
        setInfo.setDataMap(map);
        setInfo.setFieldNames(fieldNames);
        setInfo.setTitles(new String[] {fileName});
        //excel表格头部加入查询数据的日期起始值,电话,可以拼接其他的
        setInfo.setExportExcelDate("数据导出时间："+ new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()) );//设置导出日期
        setInfo.setMoreColumns(moreColumns);
        FileDownloadUtils.exportFile(request,response, setInfo, fileName);
        log.info("导出数据成功");

    }
    //用户数据 导出表格表头
    public static  String [] userExcelTitle=new String []{
            "姓名"
            ,"邮箱"
            ,"角色"
            ,"部门"
            ,"创建时间"
    };
    public static  String [] userExcelName=new String []{
            "username","mail","roleNames","deptName","createTime"
    };
}
