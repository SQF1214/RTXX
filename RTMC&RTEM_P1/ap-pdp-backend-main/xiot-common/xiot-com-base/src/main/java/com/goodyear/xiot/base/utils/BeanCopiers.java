package com.goodyear.xiot.base.utils;

import com.google.common.collect.Lists;
import org.springframework.cglib.beans.BeanCopier;

import java.util.*;
import java.util.function.Supplier;

/**
 * date: 2020/11/26
 * author: Spike
 * description: 缓存BeanCopier实例以减少创建实例所花费的时间
 */
public class BeanCopiers {

    public static final Map<String, BeanCopier> COPIERS = new HashMap<>();
    public static final String SEPERATOR = "->";

    public static <S,T> List<T> copyWithCollection(List<S> source, Supplier<T> supplier){
        List<T> target = Lists.newArrayList();
        source.forEach(src ->{
            T t = supplier.get();
            copy(src,t);
            target.add(t);
        });
        return target;
    }

    public static void copy(Object source, Object target){
        String key = genKey(source.getClass(), target.getClass());
        BeanCopier copier = null;
        if (!COPIERS.containsKey(key)){
            copier = BeanCopier.create(source.getClass(), target.getClass(), false);
            COPIERS.put(key,copier);
        }else{
            copier = COPIERS.get(key);
        }
        copier.copy(source, target, null);
    }

    /**
     * 生成缓存copier所需的key
     * key:     classNameA->classNameB
     * @param srcClazz
     * @param targetClazz
     * @return
     */
    private static String genKey(Class<?> srcClazz, Class<?> targetClazz){
        return srcClazz.getName() + SEPERATOR + targetClazz.getName();
    }
}
