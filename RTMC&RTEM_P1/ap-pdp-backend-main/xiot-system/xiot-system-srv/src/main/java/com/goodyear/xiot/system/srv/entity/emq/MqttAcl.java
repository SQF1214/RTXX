package com.goodyear.xiot.system.srv.entity.emq;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class MqttAcl extends Model<MqttAcl> {
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    private Integer allow;

    /**
     * IpAddress
     */
    private String ipaddr;

    private String username;

    private String clientid;
    /**
     * 1: subscribe, 2: publish, 3: pubsub
     */
    private Integer access;

    /**
     * Topic Filter
     */
    private String topic;


}
