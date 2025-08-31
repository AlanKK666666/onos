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
public class MultipathRttGetCommandTest {
    @Test
    public void test_doExecute(){
        MultipathRttGetCommand multipathRttGetCommand = new MultipathRttGetCommand();
        try {
            multipathRttGetCommand.doExecute();
        }catch (Exception e){
            System.out.println("doExecute fail:"+e);
        }
    }
}
