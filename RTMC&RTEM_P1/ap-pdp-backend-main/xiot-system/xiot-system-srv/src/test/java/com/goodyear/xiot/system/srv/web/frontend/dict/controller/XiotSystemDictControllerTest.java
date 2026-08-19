//package com.goodyear.xiot.system.srv.web.frontend.dict.controller;
//
//import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
//import com.goodyear.xiot.base.dto.R;
//import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
//import com.goodyear.xiot.system.srv.service.XiotSystemDictService;
//import org.junit.Before;
//import org.junit.Test;
//import org.junit.runner.RunWith;
//import org.mockito.InjectMocks;
//import org.mockito.Mock;
//import org.mockito.MockitoAnnotations;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.boot.test.mock.mockito.MockBean;
//import org.springframework.http.MediaType;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.test.context.junit4.SpringRunner;
//import org.springframework.test.web.servlet.MockMvc;
//import org.springframework.test.web.servlet.setup.MockMvcBuilders;
//
//import java.util.ArrayList;
//import java.util.List;
//
//import static org.mockito.ArgumentMatchers.*;
//import static org.mockito.Mockito.when;
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
//import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
//import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
//
//@RunWith(SpringRunner.class)
//@SpringBootTest(properties = {
//    "spring.mail.host=localhost",
//    "spring.mail.port=25",
//    "spring.mail.username=test",
//    "spring.mail.password=test"
//})
//public class XiotSystemDictControllerTest {
//
//    @MockBean
//    private JavaMailSender javaMailSender;
//
//    private MockMvc mockMvc;
//
//    @Mock
//    private XiotSystemDictService dictService;
//
//    @InjectMocks
//    private XiotSystemDictController dictController;
//
//    @Before
//    public void setUp() {
//        MockitoAnnotations.initMocks(this);
//        mockMvc = MockMvcBuilders.standaloneSetup(dictController).build();
//    }
//
//    @Test
//    public void testDictList() throws Exception {
//        // 准备测试数据
//        Page<XiotSystemDictVo> page = new Page<>();
//        when(dictService.getVoList(any(Page.class), anyString())).thenReturn(page);
//
//        // 执行测试
//        mockMvc.perform(post("/system/dict/list")
//                .param("current", "1")
//                .param("size", "10")
//                .param("type", "testType")
//                .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.code").value("0000"));
//    }
//
//    @Test
//    public void testDictListWithoutType() throws Exception {
//        // 准备测试数据
//        Page<XiotSystemDictVo> page = new Page<>();
//        when(dictService.getVoList(any(Page.class), isNull())).thenReturn(page);
//
//        // 执行测试
//        mockMvc.perform(post("/system/dict/list")
//                .param("current", "1")
//                .param("size", "10")
//                .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.code").value("0000"));
//    }
//
//    @Test
//    public void testTypeList() throws Exception {
//        // 准备测试数据
//        List<XiotSystemDictVo> typeList = new ArrayList<>();
//        when(dictService.getTypeList()).thenReturn(typeList);
//
//        // 执行测试
//        mockMvc.perform(post("/system/dict/typelist")
//                .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.code").value("0000"));
//    }
//}