package org.onosproject.store.db;

import org.onosproject.store.service.mongo.DocumentEventListener;

import java.util.List;
import java.util.Map;

/**
 * 数据库操作基础类
 * @see org.onosproject.db.IDatabase
 *
 * @author puhaiyang
 */
@Deprecated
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
     * 添加记录变更监听器
     *
     * @param collection collectionName
     * @param listener   listener
     */
    void addListener(String collection, DocumentEventListener listener);

    /**
     * 移除记录变更监听器
     *
     * @param collection collection
     * @param listener   listener
     */
    void removeListener(String collection, DocumentEventListener listener);
}
