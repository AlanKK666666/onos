package nnnmc.seanet.controller.iproute.cli;

import org.onosproject.cfg.ConfigService;
import org.onosproject.cfg.ControllerRole;
import org.onosproject.cli.AbstractRegionShellCommand;

import java.util.Map;

/**
 * @author puhaiyang
 * @since 2024/5/29 13:46
 * CenterRegionShellCommand
 */
public abstract class CenterRegionShellCommand extends AbstractRegionShellCommand {
    @Override
    protected void doExecute() throws Exception {
        ConfigService configService = get(ConfigService.class);
        if (configService.getControllerRole() == ControllerRole.CENTER_CONTROLLER) {
            //当前是中心控制器
            doCenterExecute(getCliReplies());
        } else {
            //当前是区域控制器
            doRegionExecute();
        }
    }

    /**
     * 区域控制器执行的cmd逻辑
     */
    protected abstract void doRegionExecute();

    /**
     * 中心控制器执行的cmd逻辑
     *
     * @param cliReplies 区域控制器返回的数据
     */
    protected abstract void doCenterExecute(Map<String, String> cliReplies);
}
