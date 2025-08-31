package org.onosproject.cfg;

import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * <pre>
 *  配置文件北向服务接口，用于注册监听器，监听配置文件变化时，处理相应的业务逻辑，进行配置的增删。
 *
 *  根据配置文件约定以及定义，当business下的应用配置变化时，会带上common信息通知到对应的应用
 *  当common的信息变化时，会通知business下的所有应用。目前仅支持订阅配置文件中business下一级
 *  的所有key名称：[common,ipRoute,multicast,multipath,overlay,stealth]
 *
 *  附带的common信息格式如下，如ipRoute+common，返回格式如下：
 *  {
 *      "common":{
 *          ....
 *      },
 *      "ipRoute":{
 *          ....
 *      }
 *  }
 *  如果只订阅了common，则只会返回common下一级的内容
 * <pre/>
 *
 * @author luliangwei
 * @date 2024/1/31
 * @since SeaCentralCtl 2.3.0
 **/
public interface ConfigService {

    /**
     * 获取配置文件内容，如果是获取common，则只会返回common
     * 如果是获取应用的配置，则会附带common内容
     *
     * @param key   获取需要的配置文件层级，需要传入事先约定好的key
     * @return  key对应的配置信息，附带common层级的信息;配置文件中不存在对应key时返回null
     */
    ObjectNode getConfig(String key);

    /**
     * 注册配置监听器
     *
     * @param key       注册的key，根据配置文件中的项约定
     * @param listener  监听器，处理配置变化的回调接口
     */
    void addConfigListener(String key, ConfigListener listener);

    /**
     * 移除监听器
     *
     * @param key   注册时传入的key
     * @param listener  需要删除的listener
     */
    void removeConfigListener(String key, ConfigListener listener);

    /**
     * 获取控制器的角色，判断是区域控制器还是中心控制器
     *
     * @return  控制器角色
     */
    ControllerRole getControllerRole();
}
