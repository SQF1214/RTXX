package com.goodyear.xiot.system.api.model.vo;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * @version: V1.0
 * @author: Fredric
 * @className: XiotSystemDictVo
 * @packageName: com.goodyear.xiot.admin.system.dto
 * @description: 字典前端Vo类
 * @data: 2020/3/22 8:55 上午
 **/
@Data
@ToString
@NoArgsConstructor
public class XiotSystemDictVo {


    public XiotSystemDictVo(String name, String value, String type, Long sort, String description){
        this.name=name;
        this.value=value;
        this.type=type;
        this.sort=sort;
        this.description=description;
    }

    private Long id;


    @NotBlank(message = "字典名称不允许为空")
    private String name;

    @NotBlank(message = "字典值不允许为空")
    private String value;

    @NotBlank(message = "字典类型不允许为空")
    private String type;

    private String description;

    private Long sort;
    @NotNull
    @Min(0)
    private Long parentId;

    @Length(max=60)
    private String remarks;

    private LocalDateTime createTime;

    private String createName;

    private LocalDateTime updateTime;

    private String  updateName;

    private Boolean isDelete;

    private Long tenant_id;
}
