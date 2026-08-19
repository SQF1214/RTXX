package com.goodyear.xiot.system.api.model.vo.subscribe;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 
 * </p>
 *
 * @author goodyear
 * @since 2020-08-24
 */
@Data
public class XiotSystemAppVo {


    private Long id;

    @NotEmpty(message = "需要名字")
    private String name;

    @Length(max=60)
    private String remark;

    private Long createBy;

    private String createName;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Long tenant_id;

    /**
     * appCode
     */
    @ApiModelProperty(value=" appCode",required=false)
    private String code;

    /**
     * appKey
     */
    @ApiModelProperty(value=" appKey",required=false)
    private String key;


    private List<XiotSystemAppAccountVo> accountList;

}
