package nnnmc.seanet.controller.multipath.beans;

import org.easymock.EasyMockRunner;
import org.junit.runner.RunWith;

import org.junit.Assert;
import org.junit.Test;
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
public class CustomInfoTypeTest {

    @Test
    public void test_type(){
        Assert.assertEquals(0x1,CustomInfoType.NRS_IP_C1.getType());
        Assert.assertEquals(0x2,CustomInfoType.NRS_IP_C2.getType());
        Assert.assertEquals(0x4,CustomInfoType.TROUGH_PUT.getType());
        Assert.assertEquals(0x5,CustomInfoType.RTT_TIME_STAMP.getType());
        Assert.assertEquals(0x6,CustomInfoType.PKT_LOSS.getType());
        Assert.assertEquals(Short.MAX_VALUE,CustomInfoType.UNDEFINE.getType());
    }


    @Test
    public void test_length(){
        Assert.assertEquals(16,CustomInfoType.NRS_IP_C1.getDataLen());
        Assert.assertEquals(16,CustomInfoType.NRS_IP_C2.getDataLen());
        Assert.assertEquals(4,CustomInfoType.TROUGH_PUT.getDataLen());
        Assert.assertEquals(8,CustomInfoType.RTT_TIME_STAMP.getDataLen());
        Assert.assertEquals(28,CustomInfoType.PKT_LOSS.getDataLen());
        Assert.assertEquals(0,CustomInfoType.UNDEFINE.getDataLen());
    }
    @Test
    public void test_dataLengthValid(){
        Assert.assertTrue(CustomInfoType.NRS_IP_C1.valueValid(new byte[16]));
        Assert.assertTrue(CustomInfoType.NRS_IP_C2.valueValid(new byte[16]));
        Assert.assertTrue(CustomInfoType.TROUGH_PUT.valueValid(new byte[4]));
        Assert.assertTrue(CustomInfoType.RTT_TIME_STAMP.valueValid(new byte[8]));
        Assert.assertTrue(CustomInfoType.PKT_LOSS.valueValid(new byte[28]));
        Assert.assertTrue(CustomInfoType.UNDEFINE.valueValid(new byte[0]));
    }

    @Test
    public void test_getCustomInfoType(){
        Assert.assertEquals(CustomInfoType.NRS_IP_C1,CustomInfoType.getCustomInfoType((short)0x1));
        Assert.assertEquals(CustomInfoType.NRS_IP_C2,CustomInfoType.getCustomInfoType((short)0x2));
        Assert.assertEquals(CustomInfoType.TROUGH_PUT,CustomInfoType.getCustomInfoType((short)0x4));
        Assert.assertEquals(CustomInfoType.RTT_TIME_STAMP,CustomInfoType.getCustomInfoType((short)0x5));
        Assert.assertEquals(CustomInfoType.PKT_LOSS,CustomInfoType.getCustomInfoType((short)0x6));
        Assert.assertEquals(CustomInfoType.UNDEFINE,CustomInfoType.getCustomInfoType(Short.MAX_VALUE));
    }


}
