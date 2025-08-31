package nnnmc.seanet.controller.snmp.agent.cli;

import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.Objects;

/**
 * The command to show seanet version, which is defined by seanet.version file of the current git branch name.
 *
 * @author luliangwei
 * @date 2023年4月17日
 */
@Service
@Command(scope = "onos", name = "version", description = "Show seanet version. Usage: onos:version")
public class SeanetVersionCommand extends AbstractShellCommand {

    /**
     * 默认seanet版本号文件路径
     */
    private static final String VERSION_FILE_PATH = "../seanet.version";

    @Override
    protected void doExecute() throws Exception {
        print(versionInfo());
    }

    /**
     * 获取版本信息
     *
     * @return  版本信息
     * @throws Exception    .
     */
    private String versionInfo() throws Exception{
        File file = new File(VERSION_FILE_PATH);
        BufferedReader reader = new BufferedReader(new FileReader(file));
        String line = "";
        StringBuilder sb = new StringBuilder();
        while (Objects.nonNull((line = reader.readLine()))) {
            sb.append(line).append("\r\n");
        }
        return sb.toString();
    }
}
