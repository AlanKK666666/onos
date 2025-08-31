package org.onosproject.net.region;

import java.util.Map;

/**
 * <pre>
 *  区域控制器CLI命令代理接口，用于将中心控制器执行的CLI命令通过ssh代理
 *  发送到区域控制的CLI命令行，并返回显结果
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.1.0.0
 **/
public interface IRegionCommandAgent {

    /**
     * 执行cli命令到远程
     *
     * @param command  CLI命令字符串
     * @return  每个区域对应的cli回显
     * @throws Exception    异常
     */
    Map<String, String> executeRemote(String command) throws Exception;
}
