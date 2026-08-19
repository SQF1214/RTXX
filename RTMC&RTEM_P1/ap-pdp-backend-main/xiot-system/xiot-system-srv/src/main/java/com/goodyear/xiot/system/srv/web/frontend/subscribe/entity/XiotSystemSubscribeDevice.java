package com.goodyear.xiot.system.srv.web.frontend.subscribe.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;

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
public class XiotSystemSubscribeDevice extends Model<XiotSystemSubscribeDevice> {

    private static final long serialVersionUID = 1L;
    @TableId(value = "id",type = IdType.AUTO)
    private Long id;

    /**
     * 订阅id
     */
    private Long subscribeId;

    /**
     * 设备id
     */
    private Long devId;

    private Long tenant_id;




    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
