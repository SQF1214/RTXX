package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.goodyear.xiot.device.srv.entity.XiotDevPerms;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevPerms;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 权限控制表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-12-11
 */
public interface XiotDevPermsMapper extends BaseMapper<XiotDevPerms> {

}
