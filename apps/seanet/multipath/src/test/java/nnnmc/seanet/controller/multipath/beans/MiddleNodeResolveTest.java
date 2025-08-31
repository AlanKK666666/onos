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
public class MiddleNodeResolveTest {

    @Test
    public void test_MiddleNodeResolve(){
        String detPe = "240e:39a:e22:5551:6fd2:a66e:78ed:92a3";
        String level1Na = "240e:39a:e22:5551:1117:fcec:670e:627b";
        String level1Port = "10000";
        MiddleNodeResolve middleNodeResolve = new MiddleNodeResolve();
        middleNodeResolve.setSeaepLevel1Na(level1Na);
        Assert.assertEquals(level1Na, middleNodeResolve.getSeaepLevel1Na());

        middleNodeResolve.setSeaepLevel1Port(level1Port);
        Assert.assertEquals(level1Port, middleNodeResolve.getSeaepLevel1Port());

        middleNodeResolve.setSourceDstPe(detPe);
        Assert.assertEquals(detPe, middleNodeResolve.getSourceDstPe());

        MiddleNodeResolve middleNodeResolve1 = new MiddleNodeResolve(detPe,level1Na,level1Port);
        Assert.assertEquals(level1Na, middleNodeResolve1.getSeaepLevel1Na());
        Assert.assertEquals(level1Port, middleNodeResolve1.getSeaepLevel1Port());
        Assert.assertEquals(detPe, middleNodeResolve1.getSourceDstPe());

    }
}
