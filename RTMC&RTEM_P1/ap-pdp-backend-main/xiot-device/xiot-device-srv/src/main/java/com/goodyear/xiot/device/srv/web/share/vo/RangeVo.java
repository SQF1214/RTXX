package com.goodyear.xiot.device.srv.web.share.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/10/27 9:42
 **/
@Data
public class RangeVo {
    @ApiModelProperty(value = "片区设置的唯一编号")
    private Long monitorRangeId;

    @ApiModelProperty(value = "父片区编号")
    private Long rangeParentId;

    @ApiModelProperty(value = "片区类型，辅助查找的一个字段")
    private String rangeType;

    @ApiModelProperty(value = "监测片区中文名称")
    private String monitorRangeName;

    @ApiModelProperty(value = "片区面积，单位km2")
    private Double area;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    private Long createBy;
    private String username;

    private Long posNum;
    private Long devNum;
    private List<RangeVo> childRanges;
}
