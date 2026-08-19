package com.goodyear.xiot.device.srv.config.mybatisplus.typehandler;

import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;
import org.apache.ibatis.type.TypeHandler;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/9/15 22:40
 **/
@MappedTypes(String.class)
@MappedJdbcTypes(JdbcType.VARCHAR)
public class StringTypeHandler implements TypeHandler<String> {

    @Override
    public void setParameter(PreparedStatement ps, int i, String parameter, JdbcType jdbcType) throws SQLException {
        ps.setString(i, parameter);
    }

    @Override
    public String getResult(ResultSet rs, String columnName) throws SQLException {
        String str = rs.getString(columnName);
        if (str == null || "".equals(str) || "null".equals(str)) return null;
        return str;
    }

    @Override
    public String getResult(ResultSet rs, int columnIndex) throws SQLException {
        String str = rs.getString(columnIndex);
        if (str == null || "".equals(str) || "null".equals(str)) return null;
        return str;
    }

    @Override
    public String getResult(CallableStatement cs, int columnIndex) throws SQLException {
        throw new IllegalStateException("暂未实现该方法");
    }
}
