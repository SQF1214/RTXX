//package com.goodyear.xiot.system.srv.web.frontend.unified;
//
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.goodyear.xiot.base.dto.R;
//import org.junit.Before;
//import org.junit.Test;
//import org.junit.runner.RunWith;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.boot.test.mock.mockito.MockBean;
//import org.springframework.http.MediaType;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.test.context.junit4.SpringRunner;
//import org.springframework.test.web.servlet.MockMvc;
//import org.springframework.test.web.servlet.setup.MockMvcBuilders;
//
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
//import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
//
//@RunWith(SpringRunner.class)
//@SpringBootTest(properties = {
//    "spring.mail.host=localhost",
//    "spring.mail.port=25",
//    "spring.mail.username=test",
//    "spring.mail.password=test"
//})
//public class MonitorControllerTest {
//
//    @MockBean
//    private JavaMailSender javaMailSender;
//
//    private MockMvc mockMvc;
//
//    @Before
//    public void setUp() {
//        mockMvc = MockMvcBuilders.standaloneSetup(new MonitorController()).build();
//    }
//
//    @Test
//    public void testMonitorCenterEndpoint() throws Exception {
//        mockMvc.perform(get("/system/unified/monitor/center")
//                .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk())
//                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
//    }
//
//    @Test
//    public void testMonitorCenterResponseStructure() throws Exception {
//        mockMvc.perform(get("/system/unified/monitor/center")
//                .contentType(MediaType.APPLICATION_JSON))
//                .andExpect(status().isOk())
//                .andExpect(jsonPath("$.code").value("0000"))
//                .andExpect(jsonPath("$.msg").value("success"));
//    }
//}