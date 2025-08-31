package nnnmc.seanet.controller.multipath.beans;

import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.DefaultApplicationId;
import org.junit.Assert;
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
public class AppContextTest {

    @Test
    public void test_AppId(){
        ApplicationId applicationId = new DefaultApplicationId(1,"dd");
        AppContext appContext = new AppContext();
        appContext.setAppId(applicationId);
        Assert.assertEquals(applicationId,appContext.getAppId());
    }
    @Test
    public void test_NodeId(){
        NodeId nodeId =  new NodeId("node");

        AppContext appContext = new AppContext();
        appContext.setNodeId(nodeId);
        Assert.assertEquals(nodeId,appContext.getNodeId());
    }
}
