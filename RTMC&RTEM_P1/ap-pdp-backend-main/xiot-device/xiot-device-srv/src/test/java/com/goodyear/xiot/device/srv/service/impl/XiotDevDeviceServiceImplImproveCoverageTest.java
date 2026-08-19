package com.goodyear.xiot.device.srv.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevicePropDto;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.entity.XiotDevRegion;
import com.goodyear.xiot.device.srv.entity.XiotDevRegionDevice;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevRegionMapper;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.device.srv.service.XiotDevTagRelService;
import com.goodyear.xiot.device.srv.util.IHisDataStoragePolicyUtil;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.device.srv.util.RedisUtil;
import com.goodyear.xiot.device.srv.config.rpc.AbstractQueueRpcSupport;
import com.goodyear.xiot.device.srv.service.XiotDevMapModelService;
import com.goodyear.xiot.device.srv.service.XiotDevProdService;
import com.goodyear.xiot.device.srv.emq.service.MqttUserService;
import com.goodyear.xiot.device.srv.store.service.HisDataStorageEngine;
import com.goodyear.xiot.device.srv.service.PsMonitorRangeService;
import com.goodyear.xiot.device.srv.mapper.XiotDevServiceLogMapper;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropSetReplyDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevSrvCallReplyDto;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class XiotDevDeviceServiceImplImproveCoverageTest {

    @InjectMocks
    private XiotDevDeviceServiceImpl xiotDevDeviceService;

    @Mock
    private XiotDevDeviceMapper deviceMapper;

    @Mock
    private XiotDevPermsService permsService;
    
    @Mock
    private XiotDevRegionDeviceMapper regionDeviceMapper;
    
    @Mock
    private XiotDevRegionMapper regionMapper;
    
    @Mock
    private XiotDevTagRelService tagRelService;
    
    @Mock
    private IHisDataStoragePolicyUtil policyUtil;
    
    @Mock
    private RedisTemplate<String, String> redisTemplate;
    
    @Mock
    private RedisUtil redisUtil;
    
    @Mock
    private ProdUtils prodUtils;
    
    @Mock
    private AbstractQueueRpcSupport<XiotDevSrvCallReplyDto> srvRpc;
    
    @Mock
    private AbstractQueueRpcSupport<XiotDevPropSetReplyDto> propRpc;
    
    @Mock
    private XiotDevMapModelService mapModelService;
    
    @Mock
    private XiotDevProdService prodService;
    
    @Mock
    private MqttUserService mqttUserService;
    
    @Mock
    private HisDataStorageEngine storageEngine;
    
    @Mock
    private PsMonitorRangeService rangeService;
    
    @Mock
    private XiotDevServiceLogMapper serviceLogMapper;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        // Mock the baseMapper to avoid NullPointerException
        try {
            java.lang.reflect.Field baseMapperField = com.baomidou.mybatisplus.extension.service.impl.ServiceImpl.class.getDeclaredField("baseMapper");
            baseMapperField.setAccessible(true);
            baseMapperField.set(xiotDevDeviceService, deviceMapper);
            
            // Mock the xiotDevPermsService field
            java.lang.reflect.Field permsServiceField = XiotDevDeviceServiceImpl.class.getDeclaredField("xiotDevPermsService");
            permsServiceField.setAccessible(true);
            permsServiceField.set(xiotDevDeviceService, permsService);
            
            // Mock the permsService field
            java.lang.reflect.Field permsServiceField2 = XiotDevDeviceServiceImpl.class.getDeclaredField("permsService");
            permsServiceField2.setAccessible(true);
            permsServiceField2.set(xiotDevDeviceService, permsService);
            
            // Mock other fields
            java.lang.reflect.Field deviceServiceField = XiotDevDeviceServiceImpl.class.getDeclaredField("deviceService");
            deviceServiceField.setAccessible(true);
            deviceServiceField.set(xiotDevDeviceService, xiotDevDeviceService);
            
            // Mock prodUtils field
            java.lang.reflect.Field prodUtilsField = XiotDevDeviceServiceImpl.class.getDeclaredField("prodUtils");
            prodUtilsField.setAccessible(true);
            prodUtilsField.set(xiotDevDeviceService, prodUtils);
            
            // Mock prodService field
            java.lang.reflect.Field prodServiceField = XiotDevDeviceServiceImpl.class.getDeclaredField("prodService");
            prodServiceField.setAccessible(true);
            prodServiceField.set(xiotDevDeviceService, prodService);
            
            // Mock regionDeviceMapper field
            java.lang.reflect.Field regionDeviceMapperField = XiotDevDeviceServiceImpl.class.getDeclaredField("regionDeviceMapper");
            regionDeviceMapperField.setAccessible(true);
            regionDeviceMapperField.set(xiotDevDeviceService, regionDeviceMapper);
            
            // Mock regionMapper field
            java.lang.reflect.Field regionMapperField = XiotDevDeviceServiceImpl.class.getDeclaredField("regionMapper");
            regionMapperField.setAccessible(true);
            regionMapperField.set(xiotDevDeviceService, regionMapper);
            
            // Mock redisTemplate field
            java.lang.reflect.Field redisTemplateField = XiotDevDeviceServiceImpl.class.getDeclaredField("redisTemplate");
            redisTemplateField.setAccessible(true);
            redisTemplateField.set(xiotDevDeviceService, redisTemplate);
            
            // Mock tagRelService field
            java.lang.reflect.Field tagRelServiceField = XiotDevDeviceServiceImpl.class.getDeclaredField("tagRelService");
            tagRelServiceField.setAccessible(true);
            tagRelServiceField.set(xiotDevDeviceService, tagRelService);
            
            // Mock policyUtil field
            java.lang.reflect.Field policyUtilField = XiotDevDeviceServiceImpl.class.getDeclaredField("policyUtil");
            policyUtilField.setAccessible(true);
            policyUtilField.set(xiotDevDeviceService, policyUtil);
            
            // Mock redisUtil field
            java.lang.reflect.Field redisUtilField = XiotDevDeviceServiceImpl.class.getDeclaredField("redisUtil");
            redisUtilField.setAccessible(true);
            redisUtilField.set(xiotDevDeviceService, redisUtil);
            
            // Mock srvRpc field
            java.lang.reflect.Field srvRpcField = XiotDevDeviceServiceImpl.class.getDeclaredField("srvRpc");
            srvRpcField.setAccessible(true);
            srvRpcField.set(xiotDevDeviceService, srvRpc);
            
            // Mock propRpc field
            java.lang.reflect.Field propRpcField = XiotDevDeviceServiceImpl.class.getDeclaredField("propRpc");
            propRpcField.setAccessible(true);
            propRpcField.set(xiotDevDeviceService, propRpc);
            
            // Mock mapModelService field
            java.lang.reflect.Field mapModelServiceField = XiotDevDeviceServiceImpl.class.getDeclaredField("mapModelService");
            mapModelServiceField.setAccessible(true);
            mapModelServiceField.set(xiotDevDeviceService, mapModelService);
            
            // Mock mqttUserService field
            java.lang.reflect.Field mqttUserServiceField = XiotDevDeviceServiceImpl.class.getDeclaredField("mqttUserService");
            mqttUserServiceField.setAccessible(true);
            mqttUserServiceField.set(xiotDevDeviceService, mqttUserService);
            
            // Mock storageEngine field
            java.lang.reflect.Field storageEngineField = XiotDevDeviceServiceImpl.class.getDeclaredField("storageEngine");
            storageEngineField.setAccessible(true);
            storageEngineField.set(xiotDevDeviceService, storageEngine);
            
            // Mock rangeService field
            java.lang.reflect.Field rangeServiceField = XiotDevDeviceServiceImpl.class.getDeclaredField("rangeService");
            rangeServiceField.setAccessible(true);
            rangeServiceField.set(xiotDevDeviceService, rangeService);
            
            // Mock serviceLogMapper field
            java.lang.reflect.Field serviceLogMapperField = XiotDevDeviceServiceImpl.class.getDeclaredField("serviceLogMapper");
            serviceLogMapperField.setAccessible(true);
            serviceLogMapperField.set(xiotDevDeviceService, serviceLogMapper);
        } catch (Exception e) {
            // Ignore reflection exceptions in tests
        }
        
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        
        // Set up BizContext for tests
        BizContext.setUserId(1L);
        BizContext.setTenantId(1L);
        BizContext.setRoleList(Arrays.asList("ADMIN"));
    }

    @Test
    void testAddDeviceWithValidData() {
        // Given
        DeviceAddVo deviceVo = new DeviceAddVo();
        deviceVo.setDevNo("testDeviceNo");
        deviceVo.setDevName("testDeviceName");
        deviceVo.setProdId(1L);
        
        XiotDevProd prod = new XiotDevProd();
        prod.setNetworkType(Integer.valueOf(1));
        prod.setVerifyType(Integer.valueOf(1));
        when(prodService.getById(1L)).thenReturn(prod);
        
        when(deviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0);
        when(deviceMapper.selectOneByDevNo("testDeviceNo")).thenReturn(null);
        when(deviceMapper.insert(any(XiotDevDevice.class))).thenReturn(1);
        
        // When
        XiotDevDevice result = xiotDevDeviceService.addDevice(deviceVo);
        
        // Then
        assertNotNull(result);
        verify(deviceMapper, times(1)).insert(any(XiotDevDevice.class));
    }

    @Test
    void testAddDeviceWithDuplicateData() {
        // Given
        DeviceAddVo deviceVo = new DeviceAddVo();
        deviceVo.setDevNo("testDeviceNo");
        deviceVo.setDevName("testDeviceName");
        deviceVo.setProdId(1L);
        
        XiotDevProd prod = new XiotDevProd();
        prod.setNetworkType(Integer.valueOf(1));
        prod.setVerifyType(Integer.valueOf(1));
        when(prodService.getById(1L)).thenReturn(prod);
        
        XiotDevDevice existingDevice = new XiotDevDevice();
        existingDevice.setId(1L);
        when(deviceMapper.selectOneByDevNo("testDeviceNo")).thenReturn(existingDevice);
        doNothing().when(deviceMapper).recoverDev(existingDevice);
        when(deviceMapper.updateById(any(XiotDevDevice.class))).thenReturn(Integer.valueOf(1));
        
        // When & Then
        assertDoesNotThrow(() -> {
            XiotDevDevice result = xiotDevDeviceService.addDevice(deviceVo);
            assertNotNull(result);
            verify(deviceMapper, times(1)).recoverDev(existingDevice);
            verify(deviceMapper, times(1)).updateById(any(XiotDevDevice.class));
        });
    }

    @Test
    void testDeleteDeviceWithValidData() {
        // Given
        Long deviceId = 1L;
        
        when(deviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0); // No children
        when(regionDeviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0); // No region binding
        
        XiotDevDeviceDto deviceVo = new XiotDevDeviceDto();
        deviceVo.setId(deviceId);
        deviceVo.setDevNo("testDeviceNo");
        
        XiotDevProdDto prodDto = new XiotDevProdDto();
        prodDto.setNetworkType(Integer.valueOf(1));
        prodDto.setVerifyType(Integer.valueOf(1));
        prodDto.setProdNo("testProdNo");
        deviceVo.setProdInfo(prodDto);
        
        when(deviceMapper.findById(deviceId)).thenReturn(deviceVo);
        
        // When
        assertDoesNotThrow(() -> {
            xiotDevDeviceService.deleteDevice(deviceId);
        });
        
        // Then
        verify(deviceMapper, times(1)).deleteById(deviceId);
        verify(permsService, times(1)).unbindDevice(anyString(), anyLong(), anyString(), anyList());
        verify(tagRelService, times(1)).remove(any(LambdaQueryWrapper.class));
        verify(mapModelService, times(1)).remove(any(LambdaQueryWrapper.class));
    }

    @Test
    void testFindByIdWithValidId() {
        // Given
        Long deviceId = 1L;
        
        XiotDevDeviceDto deviceDto = new XiotDevDeviceDto();
        deviceDto.setId(deviceId);
        deviceDto.setDevNo("testDeviceNo");
        
        XiotDevProdDto prodDto = new XiotDevProdDto();
        prodDto.setProdNo("testProdNo");
        deviceDto.setProdInfo(prodDto);
        
        when(deviceMapper.findById(deviceId)).thenReturn(deviceDto);
        when(valueOperations.get(anyString())).thenReturn("123456:1234567890");
        when(valueOperations.get("lastLoginTime:1:testDeviceNo")).thenReturn("1234567890");
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        
        // When
        XiotDevDeviceVo result = xiotDevDeviceService.findById(deviceId);
        
        // Then
        assertNotNull(result);
        assertEquals(deviceId, result.getId());
        assertEquals("testDeviceNo", result.getDevNo());
    }

    @Test
    void testGetStatusWithValidData() {
        // Given
        UserDomain domain = new UserDomain();
        domain.setTenantId(1L);
        domain.setUserId(1L);
        
        List<Long> devIdList = Arrays.asList(1L, 2L, 3L);
        when(permsService.getPermList(anyString(), any(UserDomain.class))).thenReturn(devIdList);
        
        when(deviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(3);
        
        // When
        Map<String, Integer> result = xiotDevDeviceService.getStatus(domain, null, null);
        
        // Then
        assertNotNull(result);
        assertTrue(result.containsKey("deviceAmount"));
        assertTrue(result.containsKey("deviceActivatedAmount"));
        assertTrue(result.containsKey("deviceOnlineAmount"));
        assertTrue(result.containsKey("deviceOfflineAmount"));
        assertTrue(result.containsKey("devicePassiveAmount"));
    }

    @Test
    void testPageDeviceWithValidData() {
        // Given
        Page<XiotDevDeviceDto> page = new Page<>();
        XiotDevDeviceVo queryVo = new XiotDevDeviceVo();
        UserDomain domain = new UserDomain();
        
        when(tagRelService.getDevOrProdIdQuery(anyList(), anyString())).thenReturn(new HashSet<>());
        when(deviceMapper.getPage(any(Page.class), any(Wrapper.class))).thenReturn(page);
        
        // When
        Page<XiotDevDeviceVo> result = xiotDevDeviceService.pageDevice(page, queryVo, domain);
        
        // Then
        assertNotNull(result);
    }

    @Test
    void testGetPageWithDevices() {
        // Given
        Page<XiotDevDeviceDto> page = new Page<>();
        page.setCurrent(1);
        page.setSize(10);
        
        XiotDevDeviceDto deviceDto = new XiotDevDeviceDto();
        deviceDto.setId(1L);
        deviceDto.setDevNo("testDevice");
        deviceDto.setTenantId("1");
        
        XiotDevProdDto prodDto = new XiotDevProdDto();
        prodDto.setProdNo("testProd");
        deviceDto.setProdInfo(prodDto);
        
        List<XiotDevDeviceDto> records = Arrays.asList(deviceDto);
        page.setRecords(records);
        
        QueryWrapper<XiotDevDevice> qw = new QueryWrapper<>();
        
        when(deviceMapper.getPage(any(Page.class), any(Wrapper.class))).thenReturn(page);
        when(valueOperations.get(anyString())).thenReturn("1609459200000");
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        
        // When
        Page<XiotDevDeviceVo> result = xiotDevDeviceService.getPage(page, qw);
        
        // Then
        assertNotNull(result);
        assertEquals(1, result.getCurrent());
        assertEquals(10, result.getSize());
        assertEquals(1, result.getRecords().size());
        assertEquals("testDevice", result.getRecords().get(0).getDevNo());
    }

    @Test
    void testFindByNos() {
        // Given
        List<String> devNos = Arrays.asList("device1", "device2");
        
        XiotDevDeviceDto deviceDto1 = new XiotDevDeviceDto();
        deviceDto1.setId(1L);
        deviceDto1.setDevNo("device1");
        
        XiotDevProdDto prodDto = new XiotDevProdDto();
        prodDto.setProdNo("prod1");
        deviceDto1.setProdInfo(prodDto);
        
        List<XiotDevDeviceDto> deviceDtos = Arrays.asList(deviceDto1);
        
        when(deviceMapper.findByNos(devNos)).thenReturn(deviceDtos);
        when(valueOperations.get(anyString())).thenReturn("123456:1234567890");
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        
        // When
        List<XiotDevDeviceDto> result = xiotDevDeviceService.findByNos(devNos);
        
        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("device1", result.get(0).getDevNo());
        assertEquals("123456", result.get(0).getPassword());
    }

    @Test
    void testControlDeviceWithOnlineDevice() {
        // Given
        XiotDevicePropDto propDto = new XiotDevicePropDto();
        propDto.setDeviceNo("testDevice");
        propDto.setProdNo("testProd");
        propDto.setSign("testSign");
        propDto.setValue("testValue");
        
        XiotDevDeviceDto deviceDto = new XiotDevDeviceDto();
        deviceDto.setStatus(DeviceConstant.ONLINE);
        
        when(deviceMapper.findByNo("testDevice")).thenReturn(deviceDto);
        when(prodUtils.getModelProperties(anyString(), anyString())).thenReturn(new ArrayList<>());
        
        CompletableFuture<XiotDevPropSetReplyDto> future = new CompletableFuture<>();
        XiotDevPropSetReplyDto replyDto = new XiotDevPropSetReplyDto();
        future.complete(replyDto);
        when(propRpc.doCall(any(), any(), any())).thenReturn(future);
        
        // When & Then
        assertDoesNotThrow(() -> {
            xiotDevDeviceService.controlDevice(propDto);
        });
    }

    @Test
    void testControlDeviceWithOfflineDevice() {
        // Given
        XiotDevicePropDto propDto = new XiotDevicePropDto();
        propDto.setDeviceNo("testDevice");
        propDto.setProdNo("testProd");
        propDto.setSign("testSign");
        propDto.setValue("testValue");
        
        XiotDevDeviceDto deviceDto = new XiotDevDeviceDto();
        deviceDto.setStatus(DeviceConstant.OFFLINE);
        
        when(deviceMapper.findByNo("testDevice")).thenReturn(deviceDto);
        
        // When & Then
        Exception exception = assertThrows(IllegalStateException.class, () -> {
            xiotDevDeviceService.controlDevice(propDto);
        });
        
        String expectedMessage = "属性修改失败：设备不在线无法下发修改指令";
        String actualMessage = exception.getMessage();
        
        assertTrue(actualMessage.contains(expectedMessage));
    }

    @Test
    void testGetPropDataListWithOnlineDevice() {
        // Given
        XiotDevicePropDto propDto = new XiotDevicePropDto();
        propDto.setDeviceNo("testDevice");
        propDto.setProdNo("testProd");
        
        XiotDevDevice device = new XiotDevDevice();
        device.setStatus(DeviceConstant.ONLINE);
        when(deviceMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(device);
        
        List<JSONObject> modelProperties = new ArrayList<>();
        JSONObject prop = new JSONObject();
        prop.put("metric", "testMetric");
        prop.put("name", "Test Metric");
        JSONObject dataType = new JSONObject();
        dataType.put("type", "int");
        JSONObject specs = new JSONObject();
        specs.put("unit", "unit");
        dataType.put("specs", specs);
        prop.put("dataType", dataType);
        modelProperties.add(prop);
        
        when(prodUtils.getModelProperties(anyString(), anyString())).thenReturn(modelProperties);
        
        Set<String> keys = new HashSet<>();
        keys.add("tenantId:testProd:testDevice:testMetric");
        when(redisUtil.getMatchKeys(anyString())).thenReturn(keys);
        
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("tenantId:testProd:testDevice:testMetric")).thenReturn("100:1609459200000");
        
        // When
        List<DevicePropVo> result = xiotDevDeviceService.getPropDataList(propDto);
        
        // Then
        assertNotNull(result);
    }

    @Test
    void testGetPropDataListWithOfflineDevice() {
        // Given
        XiotDevicePropDto propDto = new XiotDevicePropDto();
        propDto.setDeviceNo("testDevice");
        propDto.setProdNo("testProd");
        
        XiotDevDevice device = new XiotDevDevice();
        device.setStatus(DeviceConstant.OFFLINE);
        when(deviceMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(device);
        
        when(redisUtil.get(anyString())).thenReturn(null);
        
        // When
        List<DevicePropVo> result = xiotDevDeviceService.getPropDataList(propDto);
        
        // Then
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetPage() {
        // Given
        Page<XiotDevDeviceDto> page = new Page<>();
        page.setRecords(new ArrayList<>());
        page.setSize(10);
        page.setCurrent(1);
        
        Wrapper<XiotDevDevice> qw = Mockito.mock(Wrapper.class);
        
        when(deviceMapper.getPage(any(Page.class), any(Wrapper.class))).thenReturn(page);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn("1234567890");
        
        // When
        Page<XiotDevDeviceVo> result = xiotDevDeviceService.getPage(page, qw);
        
        // Then
        assertNotNull(result);
        assertEquals(10, result.getSize());
        assertEquals(1, result.getCurrent());
    }

    @Test
    void testValidateWithDuplicateDevNo() {
        // Given
        LambdaQueryWrapper<XiotDevDevice> wrapper = new LambdaQueryWrapper<>();
        when(deviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1);
        
        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            // Using reflection to test private method
            try {
                java.lang.reflect.Method validateMethod = XiotDevDeviceServiceImpl.class.getDeclaredMethod("validate", String.class, String.class);
                validateMethod.setAccessible(true);
                validateMethod.invoke(xiotDevDeviceService, "testDevNo", "testDevName");
            } catch (Exception e) {
                if (e.getCause() instanceof IllegalArgumentException) {
                    throw (IllegalArgumentException) e.getCause();
                }
            }
        });
    }

    @Test
    void testAddMqttUserWithMqttDevice() {
        // Given
        DeviceAddVo deviceVo = new DeviceAddVo();
        deviceVo.setProdId(1L);
        deviceVo.setDevNo("testDevice");
        deviceVo.setDevKey("testKey");
        deviceVo.setSalt("testSalt");
        
        XiotDevProd prod = new XiotDevProd();
        prod.setProdNo("testProd");
        prod.setNetworkType(DeviceConstant.MQTT_NETWORK_TYPE);
        prod.setVerifyType(DeviceConstant.MQTT_VERIFY_TYPE_BY_DEV);
        when(prodService.getById(1L)).thenReturn(prod);
        
        when(deviceMapper.selectOneByDevNo("testDevice")).thenReturn(null);
        when(deviceMapper.insert(any(XiotDevDevice.class))).thenReturn(1);
        
        // When & Then
        assertDoesNotThrow(() -> {
            xiotDevDeviceService.addDevice(deviceVo);
        });
        
        verify(mqttUserService, times(1)).addOrUpdateNormalUser(eq("testProd_testDevice"), anyString(), eq("testSalt"));
    }

    @Test
    void testDeleteMqttUserWithMqttDevice() {
        // Given
        Long deviceId = 1L;
        
        XiotDevDeviceDto deviceVo = new XiotDevDeviceDto();
        deviceVo.setId(deviceId);
        deviceVo.setDevNo("testDevice");
        
        XiotDevProdDto prodDto = new XiotDevProdDto();
        prodDto.setNetworkType(DeviceConstant.MQTT_NETWORK_TYPE);
        prodDto.setVerifyType(DeviceConstant.MQTT_VERIFY_TYPE_BY_DEV);
        prodDto.setProdNo("testProd");
        deviceVo.setProdInfo(prodDto);
        
        when(deviceMapper.findById(deviceId)).thenReturn(deviceVo);
        when(deviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0);
        when(regionDeviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0);
        
        // When & Then
        assertDoesNotThrow(() -> {
            xiotDevDeviceService.deleteDevice(deviceId);
        });
        
        verify(mqttUserService, times(1)).deleteMqttUser(anyString());
    }

    @Test
    void testGetFrequencyWithNonNullValue() {
        // Given
        String prodNo = "testProd";
        String devNo = "testDevice";
        String tenantId = "1";
        String redisKey = "1:testProd:testDevice:RtdInterval";
        when(valueOperations.get(redisKey)).thenReturn("120:1234567890");
        
        // When
        Integer result = xiotDevDeviceService.getFrequency(prodNo, devNo, tenantId);
        
        // Then
        assertEquals(Integer.valueOf(2), result); // 120/60 = 2
        verify(valueOperations, times(1)).get(redisKey);
    }

    @Test
    void testGetFrequencyWithNullValue() {
        // Given
        String prodNo = "testProd";
        String devNo = "testDevice";
        String tenantId = "1";
        String redisKey = "1:testProd:testDevice:RtdInterval";
        when(valueOperations.get(redisKey)).thenReturn(null);
        
        // When
        Integer result = xiotDevDeviceService.getFrequency(prodNo, devNo, tenantId);
        
        // Then
        assertNull(result);
        verify(valueOperations, times(1)).get(redisKey);
    }

    @Test
    void testGetIccidWithNonNullValue() {
        // Given
        String prodNo = "testProd";
        String devNo = "testDevice";
        String tenantId = "1";
        String redisKey = "1:testProd:testDevice:ICCID";
        when(valueOperations.get(redisKey)).thenReturn("1234567890:1234567890");
        
        // When
        String result = xiotDevDeviceService.getIccid(prodNo, devNo, tenantId);
        
        // Then
        assertEquals("1234567890", result);
        verify(valueOperations, times(1)).get(redisKey);
    }

    @Test
    void testGetIccidWithNullValue() {
        // Given
        String prodNo = "testProd";
        String devNo = "testDevice";
        String tenantId = "1";
        String redisKey = "1:testProd:testDevice:ICCID";
        when(valueOperations.get(redisKey)).thenReturn(null);
        
        // When
        String result = xiotDevDeviceService.getIccid(prodNo, devNo, tenantId);
        
        // Then
        assertEquals("", result);
        verify(valueOperations, times(1)).get(redisKey);
    }

    @Test
    void testGetY00000RtdWithNonNullValue() {
        // Given
        String prodNo = "testProd";
        String devNo = "testDevice";
        String tenantId = "1";
        String redisKey = "1:testProd:testDevice:y00000-Rtd";
        when(valueOperations.get(redisKey)).thenReturn("100:1234567890");
        
        // When
        String result = xiotDevDeviceService.getY00000Rtd(prodNo, devNo, tenantId);
        
        // Then
        assertEquals("100", result);
        verify(valueOperations, times(1)).get(redisKey);
    }

    @Test
    void testGetY00000RtdWithNullValue() {
        // Given
        String prodNo = "testProd";
        String devNo = "testDevice";
        String tenantId = "1";
        String redisKey = "1:testProd:testDevice:y00000-Rtd";
        when(valueOperations.get(redisKey)).thenReturn(null);
        
        // When
        String result = xiotDevDeviceService.getY00000Rtd(prodNo, devNo, tenantId);
        
        // Then
        assertEquals("", result);
        verify(valueOperations, times(1)).get(redisKey);
    }

    @Test
    void testGetDevPasswordWithNonNullValue() throws Exception {
        // Given
        String prodNo = "testProd";
        String devNo = "testDevice";
        String tenantId = "1";
        String redisKey = "1:testProd:testDevice:password";
        when(valueOperations.get(redisKey)).thenReturn("secret123:1234567890");
        
        // When
        // Using reflection to test private method
        java.lang.reflect.Method getDevPasswordMethod = XiotDevDeviceServiceImpl.class.getDeclaredMethod("getDevPassword", String.class, String.class, String.class);
        getDevPasswordMethod.setAccessible(true);
        String result = (String) getDevPasswordMethod.invoke(xiotDevDeviceService, prodNo, devNo, tenantId);
        
        // Then
        assertEquals("secret123", result);
        verify(valueOperations, times(1)).get(redisKey);
    }

    @Test
    void testGetDevPasswordWithNullValue() throws Exception {
        // Given
        String prodNo = "testProd";
        String devNo = "testDevice";
        String tenantId = "1";
        String redisKey = "1:testProd:testDevice:password";
        when(valueOperations.get(redisKey)).thenReturn(null);
        
        // When
        // Using reflection to test private method
        java.lang.reflect.Method getDevPasswordMethod = XiotDevDeviceServiceImpl.class.getDeclaredMethod("getDevPassword", String.class, String.class, String.class);
        getDevPasswordMethod.setAccessible(true);
        String result = (String) getDevPasswordMethod.invoke(xiotDevDeviceService, prodNo, devNo, tenantId);
        
        // Then
        assertEquals("123456", result); // Default password
        verify(valueOperations, times(1)).get(redisKey);
    }

    @Test
    void testGetLoginTimeWithNonNullValue() throws Exception {
        // Given
        String prodNo = "testProd";
        String devNo = "testDevice";
        String tenantId = "1";
        String redisKey = "lastLoginTime:1:testDevice";
        when(valueOperations.get(redisKey)).thenReturn("1609459200000"); // 2021-01-01 00:00:00 UTC
        
        // When
        // Using reflection to test method
        java.lang.reflect.Method getLoginTimeMethod = XiotDevDeviceServiceImpl.class.getDeclaredMethod("getLoginTime", String.class, String.class);
        getLoginTimeMethod.setAccessible(true);
        LocalDateTime result = (LocalDateTime) getLoginTimeMethod.invoke(xiotDevDeviceService, tenantId, devNo);
        
        // Then
        assertNotNull(result);
        assertEquals(LocalDateTime.ofInstant(Instant.ofEpochMilli(1609459200000L), ZoneId.systemDefault()), result);
        verify(valueOperations, times(1)).get(redisKey);
    }

    @Test
    void testGetLoginTimeWithNullValue() throws Exception {
        // Given
        String prodNo = "testProd";
        String devNo = "testDevice";
        String tenantId = "1";
        String redisKey = "lastLoginTime:1:testDevice";
        when(valueOperations.get(redisKey)).thenReturn(null);
        
        // When
        // Using reflection to test method
        java.lang.reflect.Method getLoginTimeMethod = XiotDevDeviceServiceImpl.class.getDeclaredMethod("getLoginTime", String.class, String.class);
        getLoginTimeMethod.setAccessible(true);
        LocalDateTime result = (LocalDateTime) getLoginTimeMethod.invoke(xiotDevDeviceService, tenantId, devNo);
        
        // Then
        assertNull(result);
        verify(valueOperations, times(1)).get(redisKey);
    }
    
    @Test
    void testGetMapModelShow() {
        // Given
        List<String> devNos = Arrays.asList("device1", "device2");
        
        // Mock the static BizContext
        BizContext.setTenantId(1L);
        
        // Mock data for baseMapper.findByProdTypeNo - all empty to avoid complex logic
        when(deviceMapper.findByProdTypeNo("ywj")).thenReturn(new ArrayList<>());
        when(deviceMapper.findByProdTypeNo("llj")).thenReturn(new ArrayList<>());
        when(deviceMapper.findByProdTypeNo("szy")).thenReturn(new ArrayList<>());
        when(deviceMapper.findByProdTypeNo("nljcz")).thenReturn(new ArrayList<>());
        when(deviceMapper.findByProdTypeNo("ylj")).thenReturn(new ArrayList<>());
        
        // When
        List<MapModelVo> result = xiotDevDeviceService.getMapModelShow(devNos);
        
        // Then
        assertNotNull(result);
        // Note: Actual behavior depends on implementation details and mocked data
        // We're primarily testing that the method executes without exception
    }
}