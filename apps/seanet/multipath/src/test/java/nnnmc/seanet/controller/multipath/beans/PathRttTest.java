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
public class PathRttTest {

    @Test
    public void test_PathRtt(){
        long rtt = 100;
        long timeStamp = 10000;
        PathRtt pathRtt = new PathRtt(rtt,timeStamp);
        Assert.assertEquals(rtt,pathRtt.getRtt());
        Assert.assertEquals(timeStamp,pathRtt.getTimeStamp());

    }
}
