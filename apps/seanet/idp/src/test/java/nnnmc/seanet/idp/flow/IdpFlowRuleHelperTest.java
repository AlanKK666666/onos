package nnnmc.seanet.idp.flow;

import nnnmc.seanet.idp.utils.ByteUtil;
import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.IndexTableId;


/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
@RunWith(EasyMockRunner.class)
public class IdpFlowRuleHelperTest {

    @Test
    public void test_getTable30FlowMeta(){
        IpAddress ipAddress = IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");
        byte[] metaData = IdpFlowRuleHelper.getTable30FlowMeta(ipAddress);
        byte[] ipBytes = new byte[16];
        System.arraycopy(metaData,0,ipBytes,0,16);
        IpAddress ipResult = IpAddress.valueOf(IpAddress.Version.INET6,ipBytes);
        Assert.assertEquals(ipAddress,ipResult);
    }

    @Test
    public void test_getTable25FlowMeta() {
        Integer index = 2099;
        byte[] metaByteData = IdpFlowRuleHelper.getTable25FlowMeta(index);
        byte[] meta1 = new byte[2];
        byte[] indexData = new byte[2];
        System.arraycopy(metaByteData,2,meta1,0,2);
        System.arraycopy(metaByteData,4,indexData,0,2);
        Short indexValue = ByteUtil.hBytes2Short(indexData);
        Short metaValue = ByteUtil.hBytes2Short(meta1);
        Assert.assertTrue(index == indexValue.intValue());
        Assert.assertTrue(0 == metaValue);
    }

    @Test
    public void test_getTable30Entry(){
        ApplicationId appId = new DefaultApplicationId(666, "testId");
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000002");
        IpAddress nextNode =  IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");
        int index = 2088;
        int  softTimeOut = 200;
        FlowRule flowRule = IdpFlowRuleHelper.getTable30Entry(appId,deviceId,nextNode,index,softTimeOut);
        Assert.assertEquals(deviceId,flowRule.deviceId());
        Assert.assertEquals(softTimeOut,flowRule.timeout());
        Assert.assertEquals(0,flowRule.hardTimeout());
        Assert.assertEquals((short)666,flowRule.appId());
        Assert.assertTrue(((IndexTableId)flowRule.table()).id() == 30);
    }

    @Test
    public void test_getTable25Entry(){
        ApplicationId appId = new DefaultApplicationId(666, "testId");
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000002");
        IpAddress nextNode =  IpAddress.valueOf("fe80::cc34:84d3:f4d9:8236");
        int index = 2088;
        int  softTimeOut = 200;
        String seaId = "59acc53a05802a08ff27bad92f830efc0aaca5cc";
        FlowRule flowRule = IdpFlowRuleHelper.getTable25Entry(appId,deviceId,seaId,index,softTimeOut);
        Assert.assertEquals(deviceId,flowRule.deviceId());
        Assert.assertEquals(softTimeOut,flowRule.timeout());
        Assert.assertEquals(0,flowRule.hardTimeout());
        Assert.assertEquals((short)666,flowRule.appId());
        Assert.assertTrue(((IndexTableId)flowRule.table()).id() == 25);
    }
}
