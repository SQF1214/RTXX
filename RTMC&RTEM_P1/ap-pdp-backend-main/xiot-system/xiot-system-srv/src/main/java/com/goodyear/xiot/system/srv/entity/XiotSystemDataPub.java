package com.goodyear.xiot.system.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 * 数据推送格式记录表
 * </p>
 *
 * @author 余卫青
 * @since 2023-12-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("xiot_system_data_pub")
@ApiModel(value="XiotSystemDataPub对象", description="数据推送格式记录表")
public class XiotSystemDataPub extends Model<XiotSystemDataPub> {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "topic 名称")
    private String topicName;

    @ApiModelProperty(value = "描述")
    private String description;

    @ApiModelProperty(value = "样例")
    private String example;

    @Override
    protected Serializable pkVal() {
        return null;
    }

}
