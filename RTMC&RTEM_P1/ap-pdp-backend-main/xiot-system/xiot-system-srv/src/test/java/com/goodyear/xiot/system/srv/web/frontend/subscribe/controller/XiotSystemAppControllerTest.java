//package com.goodyear.xiot.system.srv.web.frontend.subscribe.controller;
//
//import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.goodyear.xiot.base.dto.R;
//import com.goodyear.xiot.system.api.model.vo.subscribe.XiotSystemAppVo;
//import com.goodyear.xiot.system.srv.service.XiotSystemAppService;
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
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
//import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
//
//@RunWith(SpringRunner.class)
//@SpringBootTest(properties = {
//    "spring.mail.host=localhost",
//    "spring.mail.port=25",
//    "spring.mail.username=test",
//    "spring.mail.password=test"
//})
//public class XiotSystemAppControllerTest {
//
//    @MockBean
//    private JavaMailSender javaMailSender;
//
//    private MockMvc mockMvc;
//
//    @Mock
//    private XiotSystemAppService applicationService;
//
//    @InjectMocks
//    private XiotSystemAppController appController;
//
//    @Before
//    public void setUp() {
//        MockitoAnnotations.initMocks(this);
//        mockMvc = MockMvcBuilders.standaloneSetup(appController).build();
//    }
//
//    @Test
//    public void testAppList() throws Exception {
//        // 准备测试数据
//        Page<XiotSystemAppVo> page = new Page<>();
//        when(applicationService.getVoPage(anyLong(), anyLong(), anyString())).thenReturn(page);
//
//        // 执行测试
//        mockMvc.perform(get("/system/app/list")
//                .param("current", "1")
//                .param("size", "10")
//                .param("keyword", "test")
//                .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.code").value("0000"));
//    }
//
//    @Test
//    public void testAppListNew() throws Exception {
//        // 准备测试数据
//        List<XiotSystemAppVo> appList = new ArrayList<>();
//        when(applicationService.getList()).thenReturn(appList);
//
//        // 执行测试
//        mockMvc.perform(post("/system/app/listNew")
//                .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.code").value("0000"));
//    }
//
//    @Test
//    public void testAppListNewEndpoint() throws Exception {
//        mockMvc.perform(post("/system/app/listNew")
//                .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk());
//    }
//}