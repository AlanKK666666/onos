package org.onosproject.cfg.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

/**
 * <pre>
 * 配置文件加载器
 * <pre/>
 *
 * @author luliangwei
 * @date 2024/2/1
 * @since SeaCentralCtl 1.4.0
 **/
public class ConfigFileLoader {

    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigFileLoader.class);

    private static ObjectMapper mapper = new ObjectMapper();

    /**
     * 加载指定目录文件的配置
     *
     * @param file  需要加载的文件
     * @return  json信息
     */
    public static ObjectNode loadConfig(File file) {
        try {
            JsonNode jsonNode = mapper.readTree(file);
            if (jsonNode.isObject()) {
                return (ObjectNode) jsonNode;
            }
        } catch (Exception e) {
            LOGGER.error(String.format("load config file error, filename=%s", file.getAbsolutePath()), e);
        }
        return  null;
    }

    /**
     * 合并common和其他业务配置
     *
     * @param key1          common配置的对应key
     * @param commonNode    common配置
     * @param key2          otherNode配置对应的key
     * @param otherNode     其他应用配置
     * @return  合并后的新节点
     */
    public static ObjectNode combine(String key1, ObjectNode commonNode, String key2, ObjectNode otherNode) {
        ObjectNode parent = mapper.createObjectNode();
        parent.set(key1, commonNode);
        parent.set(key2, otherNode);
        return parent;
    }

    /**
     * 给节点外面包装一层
     * @param key       key
     * @param configNode    待包装的节点
     * @return      包装后的节点
     */
    public static ObjectNode combine(String key, ObjectNode configNode) {
        ObjectNode parent = mapper.createObjectNode();
        parent.set(key, configNode);
        return parent;
    }
}
