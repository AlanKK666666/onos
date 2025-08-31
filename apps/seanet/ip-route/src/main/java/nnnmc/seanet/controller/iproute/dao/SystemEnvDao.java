package nnnmc.seanet.controller.iproute.dao;

import nnnmc.seanet.controller.iproute.bean.SystemEnv;

import java.util.List;

/**
 * @author puhaiyang
 * @since 2023/12/05 20:30
 * SystemEnvDao
 */
public interface SystemEnvDao {
    /**
     * add
     *
     * @param systemEnv systemEnv
     */
    void add(SystemEnv systemEnv);


    /**
     * listByType
     *
     * @param type type
     * @return List<SystemEnv>
     */
    List<SystemEnv> listByType(Integer type);

    /**
     * del
     *
     * @param systemEnv systemEnv
     */
    void del(SystemEnv systemEnv);

    /**
     * list
     *
     * @param systemEnv systemEnv
     * @return List<SystemEnv>
     */
    List<SystemEnv> list(SystemEnv systemEnv);
}
