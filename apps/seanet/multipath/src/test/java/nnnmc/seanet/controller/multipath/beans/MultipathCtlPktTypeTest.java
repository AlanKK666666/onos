package nnnmc.seanet.controller.multipath.beans;



import org.easymock.EasyMockRunner;
import org.junit.runner.RunWith;

import org.junit.Assert;
import org.junit.Test;
/**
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
public class MultipathCtlPktTypeTest {

    @Test
    public void test_MultipathCtlPktType(){
        Assert.assertEquals(0x1,MultipathCtlPktType.REQUEST.getCode());
        Assert.assertEquals(0x2,MultipathCtlPktType.REPLY.getCode());
        Assert.assertEquals((byte) 0xff,MultipathCtlPktType.UNDEFINED.getCode());


        Assert.assertEquals(MultipathCtlPktType.REQUEST,MultipathCtlPktType.getMsgType((byte)0x1));
        Assert.assertEquals(MultipathCtlPktType.REPLY,MultipathCtlPktType.getMsgType((byte)0x2));
        Assert.assertEquals(MultipathCtlPktType.UNDEFINED,MultipathCtlPktType.getMsgType((byte)0xff));
    }
}
