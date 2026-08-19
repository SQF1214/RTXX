package com.goodyear.xiot.device.srv.config.mybatisplus.typehandler;

import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;
import org.apache.ibatis.type.TypeHandler;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/11/29 17:49
 **/
@MappedTypes(String.class)
@MappedJdbcTypes(JdbcType.VARCHAR)
public class DeviceStateTypeHandler implements TypeHandler<String> {
    @Override
    public void setParameter(PreparedStatement ps, int i, String parameter, JdbcType jdbcType) throws SQLException {
        ps.setString(i, parameter);
    }

    @Override
    public String getResult(ResultSet rs, String columnName) throws SQLException {
        String str = rs.getString(columnName);
        String result = "";
        if (str != null) {
            switch (str) {
                case "1":
                    result = "在线";
                    break;
                case "2":
                    result = "离线";
                    break;
                case "3":
                    result = "告警";
                    break;
                default:
                    result = "状态错误";
            }
        }
        return result;
    }

    @Override
    public String getResult(ResultSet rs, int columnIndex) throws SQLException {
        String str = rs.getString(columnIndex);
        String result = "";
        if (str != null) {
            switch (str) {
                case "1":
                    result = "在线";
                    break;
                case "2":
                    result = "离线";
                    break;
                case "3":
                    result = "告警";
                    break;
                default:
                    result = "状态错误";
            }
        }
        return result;
    }

    @Override
    public String getResult(CallableStatement cs, int columnIndex) throws SQLException {
        throw new IllegalStateException("暂未实现该方法");
    }
}
