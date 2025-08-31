package nnnmc.seanet.controller.multipath.cli;

import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;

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
public class MultipathRelayDeviceListCommandTest {
    @Test
    public void test_doExecute(){
        MultipathRelayDeviceListCommand multipathRelayDeviceListCommand = new MultipathRelayDeviceListCommand();
        try {
            multipathRelayDeviceListCommand.doExecute();
        }catch (Exception e){
            System.out.println("doExecute fail:"+e);
        }
    }
}
