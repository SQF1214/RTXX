package com.goodyear.xiot.device.srv.base.dto;

import lombok.Data;
import org.apache.commons.lang.StringUtils;

import java.util.List;

/**
 * 〈功能概述〉<br>
 *
 * @className: UserDomain
 * @package: com.goodyear.xiot.device.srv.base.dto
 * @author: fred
 * @date: 2021/12/11 15:03
 */
@Data
public class UserDomain {

    private Long tenantId;
    private Long userId;
    private List<String> roleList;
    private List<Long> groupList;

    @Override
    public String toString() {

        StringBuilder sb = new StringBuilder();
        sb.append("  tenantId: " + this.tenantId + "\r\n");
        sb.append("  userId: " + this.userId + "\r\n");
        sb.append("  roleList:  [" + StringUtils.join(roleList, ",") + "]\r\n");
        sb.append("  groupList: [" + StringUtils.join(groupList, ",") + "]\r\n");
        return sb.toString();
    }
}
