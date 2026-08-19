package com.goodyear.xiot.base.utils;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BeanMapperUtilsTest {

    public static class Source {
        private String name;
        private int age;

        public Source() {}

        public Source(String name, int age) {
            this.name = name;
            this.age = age;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getAge() {
            return age;
        }

        public void setAge(int age) {
            this.age = age;
        }
    }

    public static class Target {
        private String name;
        private int age;

        public Target() {}

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getAge() {
            return age;
        }

        public void setAge(int age) {
            this.age = age;
        }
    }

    @Test
    void testMap() {
        Source source = new Source("test", 25);
        Target target = BeanMapperUtils.map(source, Target.class);
        
        assertNotNull(target);
        assertEquals("test", target.getName());
        assertEquals(25, target.getAge());
    }

    @Test
    void testMapList() {
        List<Source> sources = new ArrayList<>();
        sources.add(new Source("test1", 25));
        sources.add(new Source("test2", 30));
        
        List<Target> targets = BeanMapperUtils.mapList(sources, Target.class);
        
        assertEquals(2, targets.size());
        assertEquals("test1", targets.get(0).getName());
        assertEquals(25, targets.get(0).getAge());
        assertEquals("test2", targets.get(1).getName());
        assertEquals(30, targets.get(1).getAge());
    }

    @Test
    void testCopy() {
        Source source = new Source("test", 25);
        Target target = new Target();
        
        BeanMapperUtils.copy(source, target);
        
        assertEquals("test", target.getName());
        assertEquals(25, target.getAge());
    }

    @Test
    void testMapWithNullSource() {
        assertThrows(Exception.class, () -> {
            Target target = BeanMapperUtils.map(null, Target.class);
            assertNull(target);
        });
    }
}