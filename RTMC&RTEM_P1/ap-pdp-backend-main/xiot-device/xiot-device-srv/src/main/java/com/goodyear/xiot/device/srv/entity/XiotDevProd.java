package com.goodyear.xiot.device.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 标签关系表表
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("xiot_dev_prod")
@ApiModel(value = "XiotDevProd对象", description = "产品表")
public class XiotDevProd extends Model<XiotDevProd> {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "产品id")
    @TableId(value = "prod_id", type = IdType.AUTO)
    private Long prodId;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    @ApiModelProperty(value = "产品类型, 对应dev_prod_type主键")
    private Long prodTypeId;

    @ApiModelProperty(value = "厂商")
    private String prodCompany;

    @ApiModelProperty(value = "产品名称")
    private String prodName;

    @ApiModelProperty(value = "产品编号")
    private String prodNo;

    @ApiModelProperty(value = "产品秘钥")
    private String prodKey;

    @ApiModelProperty(value = "图标路径")
    private String iconPath;

    @ApiModelProperty(value = "节点类型 0:直连设备 1:网关设备 2 网关子设备")
    private Integer nodeType;

    @ApiModelProperty(value = "联网类型 0:mqtt 1:tcp 2:udp 3:http 4:其他")
    private Integer networkType;

    @ApiModelProperty("验证类型：当联网类型为mqtt时，需要传入验证类型，0一型一密 1一机一密")
    private Integer verifyType;

    @ApiModelProperty(value = "逻辑删除标志 0：未删除   1：已删除")
    @TableLogic
    private String isDelete;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "更新时间")
    private LocalDateTime updateTime;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createTime;

    @ApiModelProperty(value = "是否是标准产品0 不是 1 是")
    private String isStandard;

    @ApiModelProperty(value = "心态周期，单位秒")
    private Long heart;

    @ApiModelProperty(value = "协议id")
    private Long protocolId;

    @Override
    protected Serializable pkVal() {
        return this.prodId;
    }

}
