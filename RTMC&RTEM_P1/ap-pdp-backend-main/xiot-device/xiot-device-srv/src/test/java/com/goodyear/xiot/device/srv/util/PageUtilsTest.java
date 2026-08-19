package com.goodyear.xiot.device.srv.util;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PageUtilsTest {

    @Test
    void testInitPage() {
        // Given
        Page<SourceClass> sourcePage = new Page<>(1, 10);
        sourcePage.setTotal(25);
        sourcePage.setPages(3);
        
        SourceClass source1 = new SourceClass();
        source1.setId(1L);
        source1.setName("Source 1");
        
        SourceClass source2 = new SourceClass();
        source2.setId(2L);
        source2.setName("Source 2");
        
        sourcePage.setRecords(Arrays.asList(source1, source2));
        
        // When
        Page<TargetClass> targetPage = PageUtils.init(sourcePage, TargetClass::new);
        
        // Then
        assertEquals(sourcePage.getCurrent(), targetPage.getCurrent());
        assertEquals(sourcePage.getSize(), targetPage.getSize());
        assertEquals(sourcePage.getTotal(), targetPage.getTotal());
        assertEquals(sourcePage.getPages(), targetPage.getPages());
        assertEquals(sourcePage.getRecords().size(), targetPage.getRecords().size());
        
        TargetClass target1 = targetPage.getRecords().get(0);
        assertEquals(source1.getId(), target1.getId());
        assertEquals(source1.getName(), target1.getName());
        
        TargetClass target2 = targetPage.getRecords().get(1);
        assertEquals(source2.getId(), target2.getId());
        assertEquals(source2.getName(), target2.getName());
    }
    
    @Test
    void testPrivateConstructor() {
        // PageUtils constructor should throw an exception
        assertThrows(Exception.class, () -> { //NOSONAR
            PageUtils.class.getDeclaredConstructor().newInstance(); //NOSONAR
        });
    }
    
    // Helper classes for testing
    static class SourceClass {
        private Long id;
        private String name;
        
        public Long getId() {
            return id;
        }
        
        public void setId(Long id) {
            this.id = id;
        }
        
        public String getName() {
            return name;
        }
        
        public void setName(String name) {
            this.name = name;
        }
    }
    
    static class TargetClass {
        private Long id;
        private String name;
        
        public Long getId() {
            return id;
        }
        
        public void setId(Long id) {
            this.id = id;
        }
        
        public String getName() {
            return name;
        }
        
        public void setName(String name) {
            this.name = name;
        }
    }
}