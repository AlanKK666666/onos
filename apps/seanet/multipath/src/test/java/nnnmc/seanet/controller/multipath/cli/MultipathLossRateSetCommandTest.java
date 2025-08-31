package nnnmc.seanet.controller.multipath.cli;

import nnnmc.seanet.controller.multipath.beans.AppConfig;
import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.lang.reflect.Field;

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
public class MultipathLossRateSetCommandTest {
    @Test
    public void test_doExecute(){
        MultipathLossRateSetCommand multipathLossRateSetCommand = new MultipathLossRateSetCommand();
        try {
            Class<?> commandClass = MultipathLossRateSetCommand.class;
            Field field = commandClass.getDeclaredField("lossRate");
            field.setAccessible(true);
            field.set(multipathLossRateSetCommand, "50");
        }catch (Exception e){
            System.out.println("set fail:"+e);
        }
        try {
            multipathLossRateSetCommand.doExecute();
        }catch (Exception e){
            System.out.println("doExecute fail:"+e);
        }
        Assert.assertEquals(50,AppConfig.getLossRateStandard());

    }
}
