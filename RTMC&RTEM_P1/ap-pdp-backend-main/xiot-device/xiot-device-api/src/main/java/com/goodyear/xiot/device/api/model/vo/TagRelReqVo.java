package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/12/5 12:14
 **/
@Data
public class TagRelReqVo {
    @NotNull(message = "标签id不能为空")
    private Long tagId;
    private Long prodTypeId;
    private Long prodId;
    private String devName;
    //标签类型 device/product
    @NotEmpty(message = "查询类型不能为空")
    private String type;
    //下面的点位的查询条件
    private String keyword;
    private String posName;
    private List<String> systemtype;
    private Long monitorRangeId;

}
