package com.goodyear.xiot.device.api.model.vo;

import com.goodyear.xiot.device.api.validate.UserGroupValidate;
import com.goodyear.xiot.device.api.validate.UserValidate;
import com.goodyear.xiot.device.api.validate.UserGroupValidate;
import com.goodyear.xiot.device.api.validate.UserValidate;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/1/6 16:43
 **/
@Data
public class XiotDevPermsVo {
    @NotNull(message = "用户id不能为空", groups = UserValidate.class)
    private Long userId;
    @NotNull(message = "用户组id不能为空", groups = UserGroupValidate.class)
    private Long groupId;
    private Long prodTypeId;
    private Long prodId;
    private String devName;
}
