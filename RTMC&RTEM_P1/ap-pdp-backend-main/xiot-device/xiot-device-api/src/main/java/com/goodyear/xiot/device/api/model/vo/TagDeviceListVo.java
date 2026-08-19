package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/1/10 9:58
 **/
@Data
public class TagDeviceListVo {
    @NotNull(message = "标签id不能为空")
    private Long tagId;
    @NotNull(message = "标签类型不能为空")
    private String type;
    private Long prodTypeId;
    private Long prodId;
    private String prodName;
    private String devName;
    //下面的点位的查询条件
    private String keyword;
    private String posName;
    private List<String> systemtype;
    private Long monitorRangeId;


}
