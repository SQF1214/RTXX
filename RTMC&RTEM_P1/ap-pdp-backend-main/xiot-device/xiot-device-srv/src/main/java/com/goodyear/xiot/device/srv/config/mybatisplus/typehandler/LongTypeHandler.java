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
@MappedTypes(LocalDate.class)
@MappedJdbcTypes(JdbcType.LONGVARCHAR)
public class LongTypeHandler implements TypeHandler<LocalDate> {

    @Override
    public void setParameter(PreparedStatement ps, int i, LocalDate parameter, JdbcType jdbcType) throws SQLException {
        ps.setString(i, parameter.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
    }

    @Override
    public LocalDate getResult(ResultSet rs, String columnName) throws SQLException {
        String str = rs.getString(columnName);
        if (str == null || "".equals(str) || "null".equals(str)) return null;
        return LocalDate.parse(str);
    }

    @Override
    public LocalDate getResult(ResultSet rs, int columnIndex) throws SQLException {
        String str = rs.getString(columnIndex);
        if (str == null || "".equals(str) || "null".equals(str)) return null;
        return LocalDate.parse(str);
    }

    @Override
    public LocalDate getResult(CallableStatement cs, int columnIndex) throws SQLException {
        throw new IllegalStateException("暂未实现该方法");
    }
}
