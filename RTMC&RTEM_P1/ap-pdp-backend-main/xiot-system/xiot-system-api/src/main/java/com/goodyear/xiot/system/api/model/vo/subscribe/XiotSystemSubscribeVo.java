package com.goodyear.xiot.system.api.model.vo.subscribe;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * <p>
 * 
 * </p>
 *
 * @author goodyear
 * @since 2020-08-24
 */
@Data
public class XiotSystemSubscribeVo {


    /**
     * 主键
     */
    @ApiModelProperty(value=" 主键",required=false)
    private Long id;

    /**
     * 订阅名称
     */
    @ApiModelProperty(value=" 订阅名称",required=false)
    @NotEmpty
    private String name;

    /**
     * 订阅说明
     */
    @ApiModelProperty(value=" 订阅说明",required=false)
    @Length(max=60)
    private String remark;

    /**
     * 应用id
     */
    @ApiModelProperty(value=" 应用id",required=true)
    @NotNull
    @Min(0)
    private Long appId;

    private String appName;

    /**
     * 0代表禁用1代表启用。默认禁用
     */
    @ApiModelProperty(value=" 0代表禁用1代表启用。默认禁用",required=false)
    private Integer state;

    private String topic;


    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    private Long userId;
    private Long tenant_id;
}
