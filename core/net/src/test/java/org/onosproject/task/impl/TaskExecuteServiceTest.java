package org.onosproject.task.impl;

import org.easymock.EasyMockRunner;
import org.easymock.TestSubject;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.task.ScheduleTask;

import java.util.concurrent.TimeUnit;

/**
 * @author luliangwei
 * @date 2023/11/10
 * @since SeaCentralCtl 1.4.0
 **/
@RunWith(EasyMockRunner.class)
public class TaskExecuteServiceTest {

    @TestSubject
    private TaskExecuteManager service = new TaskExecuteManager();

    @Before
    public void setup() {
        service.active(null);
    }

    @Test
    public void scheduleTest() {
        ScheduleTask ret = service.schedule(() -> {
            System.out.println("execute task test");
        });
        Assert.assertTrue(ret != null);
    }

    @Test
    public void scheduleDelayTest() {
        ScheduleTask ret = service.schedule(() -> {
            System.out.println("schedule delay test");
        }, 1, TimeUnit.MILLISECONDS);
        Assert.assertTrue(ret != null);
    }

    @Test
    public void scheduleAtFixedRateTest() {
        ScheduleTask ret = service.scheduleAtFixedRate(() -> {
            System.out.println("test task");
        }, 1, 2, TimeUnit.MILLISECONDS);
        Assert.assertTrue(ret != null);
    }

}
