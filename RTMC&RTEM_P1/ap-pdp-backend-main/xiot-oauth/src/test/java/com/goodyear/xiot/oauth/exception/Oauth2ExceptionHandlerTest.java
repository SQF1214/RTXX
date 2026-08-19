//package com.goodyear.xiot.oauth.exception;
//
//import com.goodyear.xiot.oauth.exception.Oauth2ExceptionHandler;
//import com.goodyear.xiot.oauth.api.CommonResult;
//import com.goodyear.xiot.oauth.api.ResultCode;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.security.oauth2.common.exceptions.InvalidTokenException;
//import org.springframework.security.oauth2.common.exceptions.OAuth2Exception;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//@SpringBootTest
//public class Oauth2ExceptionHandlerTest {
//
//    @Test
//    public void testHandleOauth2WithInvalidTokenException() {
//        Oauth2ExceptionHandler handler = new Oauth2ExceptionHandler();
//
//        InvalidTokenException exception = new InvalidTokenException("Invalid token");
//
//        CommonResult<String> result = handler.handleOauth2(exception);
//
//        assertNotNull(result);
//        assertEquals(ResultCode.REFRESH_TOKEN_FAILED.getCode(), result.getCode());
//        assertEquals(ResultCode.REFRESH_TOKEN_FAILED.getMessage(), result.getMessage());
//    }
//
//    @Test
//    public void testHandleOauth2WithOtherOAuth2Exception() {
//        Oauth2ExceptionHandler handler = new Oauth2ExceptionHandler();
//
//        OAuth2Exception exception = new OAuth2Exception("Other OAuth2 exception");
//
//        CommonResult<String> result = handler.handleOauth2(exception);
//
//        assertNotNull(result);
//        assertEquals(500, result.getCode());
//        assertEquals("Other OAuth2 exception", result.getMessage());
//    }
//}