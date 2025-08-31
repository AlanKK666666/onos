package nnnmc.seanet.multicast.tool;

import java.util.TimerTask;

public class TestTimerTask extends TimerTask {

    public TestTimerTask(){

    }

    @Override
    public void run() {
        // 在这里定义你的定时任务逻辑
        System.out.println("My custom task is running...");
    }
}