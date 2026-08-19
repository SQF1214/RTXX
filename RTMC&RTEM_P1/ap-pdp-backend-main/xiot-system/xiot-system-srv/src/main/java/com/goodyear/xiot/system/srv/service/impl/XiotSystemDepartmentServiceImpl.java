package com.goodyear.xiot.system.srv.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDepartmentVo;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemDepartmentMapper;
import com.goodyear.xiot.system.srv.service.XiotSystemDepartmentService;
import com.goodyear.xiot.system.srv.web.frontend.department.entity.XiotSystemDepartment;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 部门信息表 用来存放部门信息。 服务实现类
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
@Service
public class XiotSystemDepartmentServiceImpl extends ServiceImpl<XiotSystemDepartmentMapper, XiotSystemDepartment> implements XiotSystemDepartmentService {
      /*  @Autowired // NOSONAR  先注释 等user好了再加入
        private XiotAdminUserService userService;*/
    @Override
    public boolean deleteById(Long id) {
        if(this.getById(id).getParentId() == 0){//部门根目录不允许删除
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_DP_DELETE_IS_NOT_ALLOWE);
        }
        return this.removeById(id);
    }

    @Override
    public List<XiotSystemDepartmentVo> getListByParentId(Long parentId) {
        List<XiotSystemDepartment> departmentList=this.list(new QueryWrapper<XiotSystemDepartment>().lambda().eq(XiotSystemDepartment::getParentId,parentId));

        List<XiotSystemDepartmentVo> voList= BeanCopyUtil.copyListProperties(departmentList, XiotSystemDepartmentVo::new);

        return voList;
    }

    @Override
    public XiotSystemDepartmentVo getVOById(Long departmentId) {
            XiotSystemDepartment department= this.getById(departmentId);
            XiotSystemDepartmentVo vo=new XiotSystemDepartmentVo();
            BeanCopyUtil.copyProperties(department,vo);
            return vo;
    }

    @Override
    public int addDepartment(XiotSystemDepartment department) {
        this.departExists(department.getParentId());//检查父部门是否存在
        this.save(department);
        return 1;
    }

    @Override
    public int updateDepartment(XiotSystemDepartment department) {
        this.departExists(department.getParentId());//检查父部门是否存在
        this.updateById(department);
        return 1;
    }

    @Override
    public int deleteDepartmentByIds(ArrayList<Long> ids) {
        for (Long id:ids){
            //先注释 等user好了 再加入
//            List<XiotAdminUserVo> userVoList=userService.getListByDeptId(id);
//            //判断部门和用户的关系
//            if (userVoList.size()>0){
//                throw new BusinessException(SystemErrorCodeEnum.SYSTEM_DP_USERHAVE);
//            }
            //判断部门有没有字
            List subList=this.getListByParentId(id);
            if (subList.size()>0){
                throw new BusinessException(SystemErrorCodeEnum.SYSTEM_DP_USERHAVE);
            }
        }
        for (Long id:ids) {
            deleteById(id);
        }

        return 1;
    }


    public void departExists(Long departmentId) {
        if(departmentId==0){
            return;
        }

        XiotSystemDepartment department=this.getOne(new QueryWrapper<XiotSystemDepartment>().lambda().eq(XiotSystemDepartment::getDepartmentId,departmentId));
        if (department==null){
            throw new BusinessException(SystemErrorCodeEnum.SYSTEM_DP_NOPARENT);
        }
    }
}
