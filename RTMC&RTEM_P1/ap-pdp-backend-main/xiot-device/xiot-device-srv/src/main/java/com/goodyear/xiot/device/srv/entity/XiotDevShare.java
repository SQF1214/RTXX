package com.goodyear.xiot.device.srv.entity;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import java.time.LocalDateTime;
import java.io.Serializable;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * http接口共享表
 * </p>
 *
 * @author 余卫青
 * @since 2023-12-08
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("xiot_dev_share")
@ApiModel(value="XiotDevShare对象", description="http接口共享表")
public class XiotDevShare extends Model<XiotDevShare> {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "接口名称")
    private String name;

    @ApiModelProperty(value = "请求方式")
    private String method;

    @ApiModelProperty(value = "请求路径")
    private String path;

    @ApiModelProperty(value = "详情")
    private String detail;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "是否开启加密激活")
    private Integer isSecret;

    @ApiModelProperty("加密激活的密码")
    private String secret;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createTime;

    @Override
    protected Serializable pkVal() {
        return null;
    }

}
