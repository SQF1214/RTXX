package com.goodyear.xiot.system.srv.web.frontend.subscribe.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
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
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class XiotSystemSubscribe extends Model<XiotSystemSubscribe> {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 订阅名称
     */
    private String name;

    /**
     * 订阅说明
     */
    private String remark;

    /**
     * 应用id
     */
    private Long appId;

    /**
     * 0代表禁用1代表启用.启用就等于运行中。默认禁用
     */
    private Integer state;
    /**
     * 逻辑删除标志 0：未删除   1：已删除
     */
    @TableLogic
    private Boolean isDelete;


    private String topic;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    private Long userId;
    private Long tenant_id;

    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
