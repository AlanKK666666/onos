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
public class MultipathRttSetCommandTest {
    @Test
    public void test_doExecute(){
        MultipathRttSetCommand multipathRttSetCommand = new MultipathRttSetCommand();
        try {
            Class<?> commandClass = MultipathRttSetCommand.class;
            Field field = commandClass.getDeclaredField("rtt");
            field.setAccessible(true);
            field.set(multipathRttSetCommand, "60");
        }catch (Exception e){
            System.out.println("set fail:"+e);
        }
        try {
            multipathRttSetCommand.doExecute();
        }catch (Exception e){
            System.out.println("doExecute fail:"+e);
        }
        Assert.assertEquals(60, AppConfig.getRttStandard());

    }
}
