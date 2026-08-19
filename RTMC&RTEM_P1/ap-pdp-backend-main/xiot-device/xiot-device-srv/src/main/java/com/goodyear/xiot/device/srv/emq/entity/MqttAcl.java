package com.goodyear.xiot.device.srv.emq.entity;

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
 * @author 余卫青
 * @since 2022-04-08
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class MqttAcl extends Model<MqttAcl> {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 0: deny, 1: allow
     */
    private Integer allow;

    /**
     * IpAddress
     */
    private String ipaddr;

    /**
     * Username
     */
    private String username;

    /**
     * ClientId
     */
    private String clientid;

    /**
     * 1: subscribe, 2: publish, 3: pubsub
     */
    private Integer access;

    /**
     * Topic Filter
     */
    private String topic;

    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
