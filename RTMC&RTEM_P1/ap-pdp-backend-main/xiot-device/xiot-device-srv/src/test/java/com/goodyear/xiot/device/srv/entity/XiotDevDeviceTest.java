package com.goodyear.xiot.device.srv.entity;

import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class XiotDevDeviceTest {

    @Test
    void testGetAndSetId() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        Long id = 1L;

        // 执行测试
        device.setId(id);

        // 验证结果
        assertEquals(id, device.getId());
    }

    @Test
    void testGetAndSetTenantId() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        Long tenantId = 1L;

        // 执行测试
        device.setTenantId(tenantId);

        // 验证结果
        assertEquals(tenantId, device.getTenantId());
    }

    @Test
    void testGetAndSetProdId() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        Long prodId = 1L;

        // 执行测试
        device.setProdId(prodId);

        // 验证结果
        assertEquals(prodId, device.getProdId());
    }

    @Test
    void testGetAndSetGatewayId() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        Long gatewayId = 1L;

        // 执行测试
        device.setGatewayId(gatewayId);

        // 验证结果
        assertEquals(gatewayId, device.getGatewayId());
    }

    @Test
    void testGetAndSetDevName() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String devName = "测试设备";

        // 执行测试
        device.setDevName(devName);

        // 验证结果
        assertEquals(devName, device.getDevName());
    }

    @Test
    void testGetAndSetDevNo() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String devNo = "DEV001";

        // 执行测试
        device.setDevNo(devNo);

        // 验证结果
        assertEquals(devNo, device.getDevNo());
    }

    @Test
    void testGetAndSetDevKey() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String devKey = "key123";

        // 执行测试
        device.setDevKey(devKey);

        // 验证结果
        assertEquals(devKey, device.getDevKey());
    }

    @Test
    void testGetAndSetPosition() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String position = "{\"type\":\"point\",\"x\":100,\"y\":200,\"z\":0}";

        // 执行测试
        device.setPosition(position);

        // 验证结果
        assertEquals(position, device.getPosition());
    }

    @Test
    void testGetAndSetStatus() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String status = "1"; // 1:在线

        // 执行测试
        device.setStatus(status);

        // 验证结果
        assertEquals(status, device.getStatus());
    }

    @Test
    void testGetAndSetIsDelete() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String isDelete = "0"; // 0：未删除

        // 执行测试
        device.setIsDelete(isDelete);

        // 验证结果
        assertEquals(isDelete, device.getIsDelete());
    }

    @Test
    void testGetAndSetRemark() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String remark = "测试设备备注";

        // 执行测试
        device.setRemark(remark);

        // 验证结果
        assertEquals(remark, device.getRemark());
    }

    @Test
    void testGetAndSetUpdateTime() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        LocalDateTime updateTime = LocalDateTime.now();

        // 执行测试
        device.setUpdateTime(updateTime);

        // 验证结果
        assertEquals(updateTime, device.getUpdateTime());
    }

    @Test
    void testGetAndSetCreateTime() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        LocalDateTime createTime = LocalDateTime.now();

        // 执行测试
        device.setCreateTime(createTime);

        // 验证结果
        assertEquals(createTime, device.getCreateTime());
    }

    @Test
    void testGetAndSetIsEnabled() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String isEnabled = "1"; // 1：已激活

        // 执行测试
        device.setIsEnabled(isEnabled);

        // 验证结果
        assertEquals(isEnabled, device.getIsEnabled());
    }

    @Test
    void testGetAndSetPosRemark() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String posRemark = "位置备注";

        // 执行测试
        device.setPosRemark(posRemark);

        // 验证结果
        assertEquals(posRemark, device.getPosRemark());
    }

    @Test
    void testGetAndSetPosId() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String posId = "POS001";

        // 执行测试
        device.setPosId(posId);

        // 验证结果
        assertEquals(posId, device.getPosId());
    }

    @Test
    void testGetAndSetReportDate() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        LocalDate reportDate = LocalDate.now();

        // 执行测试
        device.setReportDate(reportDate);

        // 验证结果
        assertEquals(reportDate, device.getReportDate());
    }

    @Test
    void testGetAndSetExtraFields() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String extraFields = "{\"field1\":\"value1\"}";

        // 执行测试
        device.setExtraFields(extraFields);

        // 验证结果
        assertEquals(extraFields, device.getExtraFields());
    }

    @Test
    void testGetAndSetIsStartfx() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String isStartfx = "1";

        // 执行测试
        device.setIsStartfx(isStartfx);

        // 验证结果
        assertEquals(isStartfx, device.getIsStartfx());
    }

    @Test
    void testGetAndSetIsTiming() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String isTiming = "0";

        // 执行测试
        device.setIsTiming(isTiming);

        // 验证结果
        assertEquals(isTiming, device.getIsTiming());
    }

    @Test
    void testGetAndSetAssetCode() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String assetCode = "AC001";

        // 执行测试
        device.setAssetCode(assetCode);

        // 验证结果
        assertEquals(assetCode, device.getAssetCode());
    }

    @Test
    void testGetAndSetIsLj() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String isLj = "1";

        // 执行测试
        device.setIsLj(isLj);

        // 验证结果
        assertEquals(isLj, device.getIsLj());
    }

    @Test
    void testGetAndSetDevAccessMode() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String devAccessMode = "无线";

        // 执行测试
        device.setDevAccessMode(devAccessMode);

        // 验证结果
        assertEquals(devAccessMode, device.getDevAccessMode());
    }

    @Test
    void testGetAndSetSimNum() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String simNum = "SIM001";

        // 执行测试
        device.setSimNum(simNum);

        // 验证结果
        assertEquals(simNum, device.getSimNum());
    }

    @Test
    void testGetAndSetOperator() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        String operator = "中国移动";

        // 执行测试
        device.setOperator(operator);

        // 验证结果
        assertEquals(operator, device.getOperator());
    }

    @Test
    void testPkVal() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();
        Long id = 1L;
        device.setId(id);

        // 执行测试
        Serializable pk = device.pkVal();

        // 验证结果
        assertEquals(id, pk);
    }

    @Test
    void testChainSetters() {
        // 准备测试数据
        XiotDevDevice device = new XiotDevDevice();

        // 执行测试
        XiotDevDevice result = device
                .setId(1L)
                .setTenantId(1L)
                .setDevName("测试设备");

        // 验证结果
        assertEquals(device, result); // 链式调用应该返回自身
        assertEquals(1L, device.getId());
        assertEquals(1L, device.getTenantId());
        assertEquals("测试设备", device.getDevName());
    }
}