package com.goodyear.xiot.device.api.model.vo;

import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdDto;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdDto;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevDeviceVo
 * @package: com.goodyear.xiot.device.api.model.vo
 * @author: fred
 * @date: 2021/12/7 9:50
 */
@Data
public class XiotDevDeviceVo {
    @NotNull(message = "主键不能为空", groups = UpdateValidate.class)
    private Long id;
    @NotNull(message = "产品ID不能为空", groups = InsertValidate.class)
    private Long prodId;
    private Long gatewayId;
    @NotNull(message = "设备名称不能为空", groups = InsertValidate.class)
    private String devName;
    @NotNull(message = "设备编码不能为空", groups = InsertValidate.class)
    private String devNo;
    private String devKey;
    @NotNull(message = "地图中心点不能为空", groups = InsertValidate.class)
    private String position;
    private String status;
    private String remark;
    private Boolean isEnabled;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime loginTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
    private String posRemark;
    private Long regionId;
    private String prodTypeName;
    private XiotDevProdDto prodInfo;
    //产品节点类型 0:直连设备 1:网关设备 2 网关子设备
    private Integer nodeType;
    //网关设备信息
    private XiotDevDeviceDto gatewayInfo;

    private Long prodTypeId;
    private Boolean havePosId;
    private Long type;
    /**
     * 查询在指定的标签集合
     */
    private List<Long> tagId;
    //查询指定的id集合
    private List<Long> devIdList;
    private String posId;
    private String posName;
    private String nodeCode;
    private Double posX;
    private Double posY;
    private Double lon;
    private Double lat;
    private String road;
    private String systemtype;
    private List<String> systemtypeForRes;
    private String deviceSeries;
    private String deviceModel;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDate exFactoryDate;
    private String deviceIccid;
    private String deviceMonitorState;
    private String deviceOnState;
    private Long monitorRangeId;
    private String monitorObj;
    private Integer frequency;
    private String password;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDate buyDate;
    private String belongDept;
    private String operationDept;
    private String reportDept;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDate reportDate;
    private List<String> pictures;
    private String deviceCompany;
    private String username;
    private LocalDate reportDateStart;
    private LocalDate reportDateEnd;
    private String assetCode;
    private Boolean isLj;
    private String devAccessMode;
    private String isDelete;
    private String simNum;
    private String operator;
}
