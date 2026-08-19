//package com.goodyear.xiot.system.srv.web.frontend.department.controller;
//
//import com.baomidou.mybatisplus.core.toolkit.Wrappers;
//import com.goodyear.xiot.base.dto.R;
//import com.goodyear.xiot.system.api.model.vo.XiotSystemDepartmentVo;
//import com.goodyear.xiot.system.srv.service.XiotSystemDepartmentService;
//import com.goodyear.xiot.system.srv.web.frontend.department.entity.XiotSystemDepartment;
//import com.goodyear.xiot.base.utils.BeanCopyUtil;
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
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.ArgumentMatchers.anyLong;
//import static org.mockito.Mockito.when;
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
//public class XiotSystemDepartmentControllerTest {
//
//    @MockBean
//    private JavaMailSender javaMailSender;
//
//    private MockMvc mockMvc;
//
//    @Mock
//    private XiotSystemDepartmentService departmentService;
//
//    @InjectMocks
//    private XiotSystemDepartmentController departmentController;
//
//    @Before
//    public void setUp() {
//        MockitoAnnotations.initMocks(this);
//        mockMvc = MockMvcBuilders.standaloneSetup(departmentController).build();
//    }
//
//    @Test
//    public void testGetDepartmentTree() throws Exception {
//        // 准备测试数据
//        List<XiotSystemDepartment> departmentList = new ArrayList<>();
//        when(departmentService.list()).thenReturn(departmentList);
//
//        // 执行测试
//        mockMvc.perform(post("/system/department/tree")
//                .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.code").value("0000"));
//    }
//
//    @Test
//    public void testGetDepartmentInfo() throws Exception {
//        // 准备测试数据
//        XiotSystemDepartment department = new XiotSystemDepartment();
//        when(departmentService.getById(anyLong())).thenReturn(department);
//
//        // 执行测试
//        mockMvc.perform(post("/system/department/detail")
//                .param("id", "1")
//                .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.code").value("0000"));
//    }
//
//    @Test
//    public void testGetDepartmentInfoWithInvalidId() throws Exception {
//        // 执行测试，传入无效ID应该会抛出异常
//        mockMvc.perform(post("/system/department/detail")
//                .param("id", "-1")
//                .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.code").value("9996"));
//    }
//
//    @Test
//    public void testGetDepartmentInfoList() throws Exception {
//        // 准备测试数据
//        List<XiotSystemDepartmentVo> voList = new ArrayList<>();
//        when(departmentService.getListByParentId(anyLong())).thenReturn(voList);
//
//        // 执行测试
//        mockMvc.perform(post("/system/department/subList")
//                .param("id", "1")
//                .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.code").value("0000"));
//    }
//}