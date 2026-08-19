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
public class DeviceEnableStateTypeHandler implements TypeHandler<String> {
    @Override
    public void setParameter(PreparedStatement ps, int i, String parameter, JdbcType jdbcType) throws SQLException {
        ps.setString(i, parameter);
    }

    @Override
    public String getResult(ResultSet rs, String columnName) throws SQLException {
        String str = rs.getString(columnName);
        if (str != null) {
            if ("0".equals(str)) return "未激活";
            else if ("1".equals(str)) return "已激活";
        }
        return "激活状态错误";
    }

    @Override
    public String getResult(ResultSet rs, int columnIndex) throws SQLException {
        String str = rs.getString(columnIndex);
        if (str != null) {
            if ("0".equals(str)) return "未激活";
            else if ("1".equals(str)) return "已激活";
        }
        return "激活状态错误";
    }

    @Override
    public String getResult(CallableStatement cs, int columnIndex) throws SQLException {
        throw new IllegalStateException("暂未实现该方法");
    }
}
