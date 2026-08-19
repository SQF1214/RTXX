package com.goodyear.xiot.system.srv.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDepartmentVo;
import com.goodyear.xiot.system.srv.web.frontend.department.entity.XiotSystemDepartment;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 部门信息表 用来存放部门信息。 服务类
 * </p>
 *
 * @author goodyear
 * @since 2020-03-22
 */
public interface XiotSystemDepartmentService extends IService<XiotSystemDepartment> {

    boolean deleteById(Long id);

    List<XiotSystemDepartmentVo> getListByParentId(Long parentId);

    XiotSystemDepartmentVo getVOById(Long departmentId);

    int addDepartment(XiotSystemDepartment department);

    int updateDepartment(XiotSystemDepartment department);


    int deleteDepartmentByIds(ArrayList<Long> ids);
}
