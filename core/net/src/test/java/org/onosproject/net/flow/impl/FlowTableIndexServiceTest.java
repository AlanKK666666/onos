package org.onosproject.net.flow.impl;

import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.easymock.TestSubject;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;
import org.roaringbitmap.RoaringBitmap;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/11/28
 * @since SeaCentralCtl 1.4.0
 **/
@RunWith(EasyMockRunner.class)
public class FlowTableIndexServiceTest {


    @Mock(type = MockType.NICE)
    private IDatabase database;
    @TestSubject
    private FlowTableIndexServiceImpl indexService = new FlowTableIndexServiceImpl(database);

    private List<Map<String, Object>> dbResult;

    private DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");

    private int tableId = 34;

    @Before
    public void setup() {
        RoaringBitmap bitmap = new RoaringBitmap();
        bitmap.add(0);
        bitmap.add(1);
        int size = bitmap.serializedSizeInBytes();
        ByteBuffer buffer = ByteBuffer.allocate(size);
        bitmap.serialize(buffer);
        Map<String, Object> dbData = new HashMap<>();
        dbData.put("deviceId", deviceId.toString());
        dbData.put("tableId", tableId);
        dbData.put("bitmap", Base64.getEncoder().encodeToString(buffer.array()));
        dbResult = new ArrayList<>();
        dbResult.add(dbData);
    }

    @Test
    public void testGetAvaliableIndexs() {
        EasyMock.expect(database.query(EasyMock.anyString(), EasyMock.anyObject(), EasyMock.anyString()))
                .andReturn(dbResult);
        EasyMock.replay(database);
        List<Long> list = indexService.getAvaliableIndexs(deviceId, tableId, 10);
        Assert.assertEquals(10, list.size());
    }

    @Test
    public void testGetNextAvaliableIndex() {
        EasyMock.expect(database.query(EasyMock.anyString(), EasyMock.anyObject()))
                .andReturn(dbResult);
        EasyMock.replay(database);
        long index = indexService.getNextAvaliableIndex(deviceId, tableId);
        Assert.assertEquals(2, index);
    }
}
