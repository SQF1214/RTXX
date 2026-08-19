package com.goodyear.xiot.device.srv.util;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.BeanUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/1/4 12:23
 **/
public class PageUtils {
    private PageUtils() {
        throw new IllegalStateException("该类禁止实例化");
    }

    public static <S, T> Page<T> init(Page<S> source, Supplier<T> targetClazz) {
        Page<T> target = new Page<>(source.getCurrent(), source.getSize());
        target.setTotal(source.getTotal());
        target.setPages(source.getPages());
        List<T> targetList = new ArrayList<>();
        for (S s : source.getRecords()) {
            T t = targetClazz.get();
            BeanUtils.copyProperties(s, t);
            targetList.add(t);
        }
        target.setRecords(targetList);
        return target;
    }

}
