package org.onosproject.db;

import com.google.common.util.concurrent.MoreExecutors;
import com.mongodb.bulk.BulkWriteResult;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.WriteModel;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.onosproject.store.service.mongo.DocumentEventListener;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

/**
 * 数据库操作基础类
 *
 * @author puhaiyang
 */
public interface IDatabase {

    /**
     * 插入数据
     */
    boolean insert(String collection, Map<String, Object> document);

    /**
     * 删除数据
     */
    long delete(String collection, Map<String, Object> filter);

    /**
     * 更新数据
     */
    long update(String collection, Map<String, Object> filter, Map<String, Object> update);

    /**
     * 更新数据
     */
    long update(String collection, Bson filters, Bson update, UpdateOptions updateOptions);

    /**
     * 查询数据,返回指定字段
     *
     * @param fields 返回指定字段，不传时返回所有字段
     */
    List<Map<String, Object>> query(String collection, Map<String, Object> filter, String... fields);

    /**
     * 批量插入数据
     */
    long batchInsert(String collection, List<Map<String, Object>> documents);

    /**
     * 批量删除数据
     */
    long batchDelete(String collection, List<Map<String, Object>> filters);

    /**
     * 批量删除，条件为or
     *
     * @param collection   collection
     * @param orConditions orConditions
     */
    long batchDeleteByOrCondition(String collection, Map<String, List<Object>> orConditions);

    /**
     * 批量操作数据库
     *
     * @param collection   collection
     * @param writeModels 操作的list
     * @return 批量操作结果
     */
    BulkWriteResult bulkWrite(String collection, List<? extends WriteModel<Document>> writeModels);

    /**
     * 添加记录变更监听器
     *
     * @param collection collectionName
     * @param listener   listener
     */
    default void addListener(String collection, DocumentEventListener listener) {
        addListener(collection, listener, MoreExecutors.directExecutor());
    }

    /**
     * 添加记录变更监听器
     *
     * @param collection collectionName
     * @param listener   listener
     * @param executor   executor
     */
    void addListener(String collection, DocumentEventListener listener, Executor executor);

    /**
     * 移除记录变更监听器
     *
     * @param collection collection
     * @param listener   listener
     */
    void removeListener(String collection, DocumentEventListener listener);

    /**
     * 创建或修改collection
     *
     * @param collection                   collectionName
     * @param changeStreamPreAndPostImages 是否需要开启变更前后通知,一般为false
     */
    void createOrModCollection(String collection, boolean changeStreamPreAndPostImages);

    /**
     * 创建索引<br>
     * 如果collection不存在，将会自动创建
     *
     * @param collection collection
     * @param fieldNames fieldNames
     * @return true/false
     */
    void createIndex(String collection, List<String> fieldNames);

    /**
     * 创建索引<br>
     * 如果collection不存在，将会自动创建
     *
     * @param collection collection
     * @param fieldNames fieldNames
     * @param unique     是否为唯一索引
     * @return true/false
     */
    void createIndex(String collection, List<String> fieldNames, boolean unique);
}
