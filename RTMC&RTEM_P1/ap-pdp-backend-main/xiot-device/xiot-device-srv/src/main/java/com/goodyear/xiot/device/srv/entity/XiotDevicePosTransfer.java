package com.goodyear.xiot.device.srv.entity;
import com.baomidou.mybatisplus.annotation.TableName;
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
 * 设备点位迁移记录表
 * </p>
 *
 * @author 余卫青
 * @since 2024-01-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("xiot_device_pos_transfer")
@ApiModel(value="XiotDevicePosTransfer对象", description="设备点位迁移记录表")
public class XiotDevicePosTransfer extends Model<XiotDevicePosTransfer> {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "设备id")
    private Long devId;

    @ApiModelProperty(value = "旧点位id")
    private String sourcePosId;

    @ApiModelProperty(value = "迁移后点位id")
    private String targetPosId;

    @ApiModelProperty(value = "迁移时间")
    private LocalDateTime createTime;

    @ApiModelProperty(value = "迁移理由")
    private String description;

    @ApiModelProperty(value = "责任人")
    private Long createBy;

    @Override
    protected Serializable pkVal() {
        return null;
    }

}
