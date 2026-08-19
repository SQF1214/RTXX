package com.goodyear.xiot.system.srv.web.frontend.notice.util;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import lombok.SneakyThrows;
import org.apache.commons.lang3.StringUtils;

import javax.xml.bind.ValidationException;
import java.util.List;
import java.util.function.Supplier;

/**
 * @program: xiot_platform
 * @description:便利方法
 * @author: hcy
 * @create: 2021-03-05 11:39
 */
public class XiotNoticeHelper {
    @SneakyThrows
    public static void throwParamException() {
        throw new ValidationException("参数错误");
    }

    public static <S, T> Page<T> copyPage(Page<S> sources, Supplier<T> target) {
        Page<T> resultPage=new Page<>();
        BeanCopyUtil.copyProperties(sources,resultPage);
        List<T> targetRecords= BeanCopyUtil.copyListProperties(resultPage.getRecords(),target);
        resultPage.setRecords(targetRecords);
        return resultPage;
    }

    public static <S, T> T copyObject(S sources, Supplier<T> target) {
        T t = target.get();
        BeanCopyUtil.copyProperties(sources,t);
        return t;
    }

    public static Long currentUserId() {
        String userId = BizContext.getUserId().toString();
        if (userId != null) {
            return Long.valueOf(userId);
        } else {
            return null;
        }
    }
}