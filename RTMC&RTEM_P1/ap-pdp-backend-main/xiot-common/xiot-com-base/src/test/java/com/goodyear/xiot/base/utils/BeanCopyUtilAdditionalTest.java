package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BeanCopyUtilAdditionalTest {

    // 测试用的源类
    public static class Source {
        private String name;
        private Integer age;
        private String email;
        private String address;

        public Source() {}

        public Source(String name, Integer age, String email, String address) {
            this.name = name;
            this.age = age;
            this.email = email;
            this.address = address;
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

        public String getAddress() {
            return address;
        }

        public void setAddress(String address) {
            this.address = address;
        }
    }

    // 测试用的目标类
    public static class Target {
        private String name;
        private Integer age;
        private String email;
        private String phone;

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

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }
    }

    @Test
    @DisplayName("测试getNullPropertyNames边界情况")
    public void testGetNullPropertyNamesEdgeCases() {
        // 测试所有属性都为null的情况
        Source source = new Source();
        String[] nullProperties = BeanCopyUtil.getNullPropertyNames(source);
        assertNotNull(nullProperties);
        assertEquals(4, nullProperties.length); // name, age, email, address
        
        // 测试所有属性都有值的情况
        Source source2 = new Source("张三", 25, "zhangsan@example.com", "北京市");
        String[] nullProperties2 = BeanCopyUtil.getNullPropertyNames(source2);
        assertNotNull(nullProperties2);
        assertEquals(0, nullProperties2.length);
    }

    @Test
    @DisplayName("测试空列表处理")
    public void testCopyListPropertiesWithEmptyList() {
        List<Source> sourceList = new ArrayList<>();
        List<Target> targetList = BeanCopyUtil.copyListProperties(sourceList, Target::new);
        
        assertNotNull(targetList);
        assertEquals(0, targetList.size());
    }

    @Test
    @DisplayName("测试带回调函数的列表属性复制功能的复杂场景")
    public void testCopyListPropertiesWithComplexCallback() {
        List<Source> sourceList = new ArrayList<>();
        sourceList.add(new Source("张三", 25, "zhangsan@example.com", "北京市"));
        sourceList.add(new Source("李四", 30, "lisi@example.com", "上海市"));
        
        List<Target> targetList = BeanCopyUtil.copyListProperties(sourceList, Target::new, (source, target) -> {
            // 在回调中设置phone字段为email的一部分
            if (source.getEmail() != null && source.getEmail().contains("@")) {
                String[] parts = source.getEmail().split("@");
                target.setPhone(parts[0]); // 使用@之前的部分作为phone
            }
            
            // 修改name字段
            target.setName("尊敬的" + source.getName());
        });
        
        assertNotNull(targetList);
        assertEquals(2, targetList.size());
        assertEquals("尊敬的张三", targetList.get(0).getName());
        assertEquals(Integer.valueOf(25), targetList.get(0).getAge());
        assertEquals("zhangsan@example.com", targetList.get(0).getEmail());
        assertEquals("zhangsan", targetList.get(0).getPhone());
        
        assertEquals("尊敬的李四", targetList.get(1).getName());
        assertEquals(Integer.valueOf(30), targetList.get(1).getAge());
        assertEquals("lisi@example.com", targetList.get(1).getEmail());
        assertEquals("lisi", targetList.get(1).getPhone());
    }

    @Test
    @DisplayName("测试源列表包含null元素的情况")
    public void testCopyListPropertiesWithNullElements() {
        List<Source> sourceList = new ArrayList<>();
        sourceList.add(new Source("张三", 25, "zhangsan@example.com", "北京市"));
        sourceList.add(null);
        sourceList.add(new Source("李四", 30, "lisi@example.com", "上海市"));
        
        // 由于源列表中包含null元素，copyProperties方法会抛出IllegalArgumentException异常
        assertThrows(IllegalArgumentException.class, () -> {
            BeanCopyUtil.copyListProperties(sourceList, Target::new);
        });
    }
}