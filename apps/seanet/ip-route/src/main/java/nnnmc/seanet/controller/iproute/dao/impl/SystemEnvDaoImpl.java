package nnnmc.seanet.controller.iproute.dao.impl;

import nnnmc.seanet.controller.iproute.bean.SystemEnv;
import nnnmc.seanet.controller.iproute.dao.SystemEnvDao;
import org.apache.commons.collections.CollectionUtils;
import org.onosproject.db.IDatabase;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author puhaiyang
 * @since 2023/12/06 20:31
 * SystemEnvDaoImpl
 */
@Component(immediate = true)
public class SystemEnvDaoImpl implements SystemEnvDao {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IDatabase iDatabase;
    /**
     * collectionName,tableName
     */
    private final String collectionName = "system_env_table";


    @Override
    public void add(SystemEnv systemEnv) {
        if (systemEnv == null) {
            return;
        }
        Map<String, Object> map = systemEnv.identitiyMap();
        List<Map<String, Object>> maps = iDatabase.query(collectionName, map);
        if (CollectionUtils.isEmpty(maps)) {
            //不存在，则新增
            iDatabase.insert(collectionName, systemEnv.toMap());
        } else {
            log.warn("already exist,info={}", systemEnv);
        }
    }

    @Override
    public List<SystemEnv> listByType(Integer type) {
        return list(new SystemEnv(null, type, null));
    }

    @Override
    public void del(SystemEnv systemEnv) {
        iDatabase.delete(collectionName, systemEnv.toSelectiveMap());
    }

    @Override
    public List<SystemEnv> list(SystemEnv systemEnv) {
        List<Map<String, Object>> mapList = iDatabase.query(collectionName, systemEnv.toSelectiveMap());
        List<SystemEnv> resultList = new ArrayList<>();
        for (Map<String, Object> map : mapList) {
            SystemEnv sysEnvDb = SystemEnv.valueOf(map);
            if (sysEnvDb != null) {
                resultList.add(sysEnvDb);
            }
        }
        return resultList;
    }
}
