package com.goodyear.xiot.device.srv.entity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;
import java.io.Serializable;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
/**
 * <p>
 * 设备影子指令表
 * </p>
 *
 * @author 余卫青
 * @since 2023-09-22
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@ApiModel(value="XiotDevShadow对象", description="设备影子指令表")
public class XiotDevShadow extends Model<XiotDevShadow> {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @ApiModelProperty(value = "设备编码")
    private String devNo;

    @ApiModelProperty(value = "命令下发时间")
    private LocalDateTime createTime;

    @ApiModelProperty(value = "执行时间")
    private LocalDateTime executeTime;

    @ApiModelProperty(value = "状态：0 待执行 1 已执行")
    private Integer status;

    @ApiModelProperty(value = "参数")
    private String params;

    @ApiModelProperty(value = "返回值")
    private String returnData;

    @ApiModelProperty(value = "类型：1 属性修改 2 服务调用")
    private Integer type;

    @Override
    protected Serializable pkVal() {
        return null;
    }

}
