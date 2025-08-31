package nnnmc.seanet.controller.iproute.service.impl.cfg;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.TreeTraversingParser;
import nnnmc.seanet.controller.iproute.bean.cfg.CfgUptResult;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * @author puhaiyang
 * @since 2024/2/1 14:54
 * AppConfigService impl
 * T: config of configFile
 * V: exist config
 */
@Deprecated
public abstract class BaseConfigProcessor<T, V> {
    protected final Logger log = LoggerFactory.getLogger(getClass());

    protected abstract TypeReference<List<T>> getTypeReference();

    /**
     * handleConfigNode
     *
     * @param configNode configNode
     * @param needFlush  needFlush
     */
    public void handleConfigNode(JsonNode configNode, boolean needFlush) {
        if (configNode == null) {
            log.debug("cfgNode is null,ignored");
            return;
        }
        if (configNode.isEmpty()) {
            // 配置为[]，根据规范以清空处理
            clearConfig();
            log.debug("cfgNode is empty,clearConfig");
            return;
        }
        if (needFlush) {
            // nodes of config file not null,clear exist configs
            clearConfig();
        }
        List<T> cfgList = new ArrayList<>();
        ObjectMapper objectMapper = new ObjectMapper();
        try {
            // 将 ObjectNode 转化为 JsonParser
            JsonParser jsonParser = new TreeTraversingParser(configNode);
            cfgList = objectMapper.readValue(jsonParser, getTypeReference());
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (CollectionUtils.isEmpty(cfgList)) {
            log.info("cfgList is empty,doNothing.configNode={}", configNode);
        } else {
            //get insert/update/delete config list
            CfgUptResult<T, V> cfgUptResult = getCfgUptResult(cfgList);
            processCfgList(cfgUptResult);
        }
    }

    /**
     * clearConfig
     */
    protected abstract void clearConfig();

    private void processCfgList(CfgUptResult<T, V> cfgUptResult) {
        processAddList(cfgUptResult.getAddList());
        processUpdateList(cfgUptResult.getUpdateList());
        processDeleteList(cfgUptResult.getDeleteList());
    }

    /**
     * processAddList
     *
     * @param addList addList
     */
    protected abstract void processAddList(List<T> addList);

    /**
     * processUpdateList
     *
     * @param updateList updateList
     */
    protected abstract void processUpdateList(List<T> updateList);

    /**
     * processDeleteList
     *
     * @param deleteList deleteList
     */
    protected abstract void processDeleteList(List<V> deleteList);

    /**
     * 得到add、update、delete类型的配置数据列表
     *
     * @param cfgList cfgList
     * @return CfgUptResult
     */
    protected abstract CfgUptResult<T, V> getCfgUptResult(List<T> cfgList);

    private boolean isEmpty(JsonNode jsonNode) {
        return jsonNode == null || jsonNode.isEmpty();
    }
}
