package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BeanCopyUtilTest {

    // 测试用的源类
    public static class Source {
        private String name;
        private Integer age;
        private String email;

        public Source() {}

        public Source(String name, Integer age, String email) {
            this.name = name;
            this.age = age;
            this.email = email;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Integer getAge() {
            return age;
        }

        public void setAge(Integer age) {
            this.age = age;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    // 测试用的目标类
    public static class Target {
        private String name;
        private Integer age;
        private String email;

        public Target() {}

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Integer getAge() {
            return age;
        }

        public void setAge(Integer age) {
            this.age = age;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    @Test
    @DisplayName("测试基本的Bean复制功能")
    public void testCopyProperties() {
        Source source = new Source("张三", 25, "zhangsan@example.com");
        Target target = new Target();
        
        BeanCopyUtil.copyProperties(source, target);
        
        assertEquals("张三", target.getName());
        assertEquals(Integer.valueOf(25), target.getAge());
        assertEquals("zhangsan@example.com", target.getEmail());
    }

    @Test
    @DisplayName("测试列表属性复制功能")
    public void testCopyListProperties() {
        List<Source> sourceList = new ArrayList<>();
        sourceList.add(new Source("张三", 25, "zhangsan@example.com"));
        sourceList.add(new Source("李四", 30, "lisi@example.com"));
        
        List<Target> targetList = BeanCopyUtil.copyListProperties(sourceList, Target::new);
        
        assertNotNull(targetList);
        assertEquals(2, targetList.size());
        assertEquals("张三", targetList.get(0).getName());
        assertEquals(Integer.valueOf(25), targetList.get(0).getAge());
        assertEquals("zhangsan@example.com", targetList.get(0).getEmail());
        assertEquals("李四", targetList.get(1).getName());
        assertEquals(Integer.valueOf(30), targetList.get(1).getAge());
        assertEquals("lisi@example.com", targetList.get(1).getEmail());
    }

    @Test
    @DisplayName("测试带回调函数的列表属性复制功能")
    public void testCopyListPropertiesWithCallback() {
        List<Source> sourceList = new ArrayList<>();
        sourceList.add(new Source("张三", 25, "zhangsan@example.com"));
        
        List<Target> targetList = BeanCopyUtil.copyListProperties(sourceList, Target::new, (source, target) -> {
            // 在回调中修改目标对象
            target.setName("修改后的" + source.getName());
        });
        
        assertNotNull(targetList);
        assertEquals(1, targetList.size());
        assertEquals("修改后的张三", targetList.get(0).getName());
        assertEquals(Integer.valueOf(25), targetList.get(0).getAge());
        assertEquals("zhangsan@example.com", targetList.get(0).getEmail());
    }

    @Test
    @DisplayName("测试获取null属性名称功能")
    public void testGetNullPropertyNames() {
        Source source = new Source();
        source.setName("张三");
        // age和email字段为null
        
        String[] nullProperties = BeanCopyUtil.getNullPropertyNames(source);
        
        assertNotNull(nullProperties);
        assertEquals(2, nullProperties.length);
        // 应该包含age和email字段
        boolean hasAge = false;
        boolean hasEmail = false;
        for (String prop : nullProperties) {
            if ("age".equals(prop)) {
                hasAge = true;
            }
            if ("email".equals(prop)) {
                hasEmail = true;
            }
        }
        assertTrue(hasAge);
        assertTrue(hasEmail);
    }

    @Test
    @DisplayName("测试null列表处理")
    public void testCopyListPropertiesWithNullList() {
        List<Target> targetList = BeanCopyUtil.copyListProperties(null, Target::new);
        assertNull(targetList);
    }
}