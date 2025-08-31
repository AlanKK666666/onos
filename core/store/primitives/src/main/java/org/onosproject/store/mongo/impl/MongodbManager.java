package org.onosproject.store.mongo.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.apache.commons.lang3.StringUtils;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

@Component(immediate = true, enabled = false,
        service = {
            MongodbManager.class
})
public class MongodbManager{
    private final Logger log = LoggerFactory.getLogger(getClass());
    private static final File CONFIG_FILE = new File("/opt/ctl_config/public/config.json");

    /**
     * mongo db在配置文件中对应配置的key
     */
    private static final String MONGODB_CONFIG_KEY = "mongodb";

    private MongoClient mongoClient;
    private MongoDatabase mongoDatabase;
//    private MongoTemplate template;

    public MongoDatabase getMongoDatabase() {
        return mongoDatabase;
    }

    @Activate
    public void activate() {
        String dbName = mongoDbInit();
        //if db not exist,will auto create
        mongoDatabase = mongoClient.getDatabase(dbName);
//        template = new MongoTemplate(new SimpleMongoClientDatabaseFactory(mongoClient, dbName));
//        log.info("Mongodb manager Started, template={}", template);
    }

    private String mongoDbInit() {
        String dbName = "seanet_ctl";
        String uri = "mongodb://onos:RockAndRoll666!@127.0.0.1:30001,127.0.0.1:30002,127.0.0.1:30003/?replicaSet=seanetReplset";
        if (CONFIG_FILE.exists()) {
            try {
                log.info("load from config files,path:{}", CONFIG_FILE.getAbsolutePath());
                ObjectNode root = (ObjectNode) new ObjectMapper().readTree(CONFIG_FILE);
                ObjectNode systemNode = (ObjectNode) root.get("system");
                ObjectNode mongoNode = (ObjectNode) systemNode.get(MONGODB_CONFIG_KEY);
                JsonNode uriJsonNode = mongoNode.get("uri");
                JsonNode dbNamejsonNode = mongoNode.get("dbname");
                if (uriJsonNode != null && StringUtils.isNotBlank(uriJsonNode.textValue())) {
                    uri = uriJsonNode.textValue();
                }
                if (dbNamejsonNode != null && StringUtils.isNotBlank(dbNamejsonNode.textValue())) {
                    dbName = dbNamejsonNode.textValue();
                }
            } catch (Exception e) {
                log.error("err:", e);
            }
        }
        log.info("configFileUri :{},configDbName:{},load uri:{} dbName:{}", uri, dbName, uri, dbName);
        mongoClient = MongoClients.create(uri);
        return dbName;
    }

    @Deactivate
    public void deactivate() {
        mongoClient.close();
        log.info("Stopped");
    }

//    @Override
//    public MongoTemplate getTemplate() {
//        return template;
//    }
}
