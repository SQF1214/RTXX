package com.goodyear.xiot.device.api.model.vo;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * <p>
 * 标签关系表表
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
@Data
public class XiotDevTagRelVo {

    private Long id;
    @NotNull(message = "标签id不能为空")
    private Long tagId;
    private Long prodId;
    private Long devId;
    private String relId;

    private String tagKey;
    private String tagType;
    private List<Long> prodIdList;
    private List<Long> devIdList;
    private List<String> relIdList;
    private String tagValue;
    private String devName;
    private String prodName;
    private String monitorRangeName;
    private String deviceCompany;
    private Long prodTypeId;
    private String prodTypeName;
    private String status;
    private String isEnabled;
    private Long tagRelId;
}
