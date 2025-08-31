package org.onosproject.cluster;


import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * @author puhaiyang
 * NodeDiscoverService
 */
public interface NodeDiscoverService {
    /**
     * getNodes
     *
     * @return Set<Node>
     */
    Set<Node> getNodes();

    /**
     * join
     *
     * @param node node
     * @return CompletableFuture<Void>
     */
    CompletableFuture<Void> join(Node node);

    /**
     * leave
     *
     * @param node node
     * @return CompletableFuture<Void>
     */
    CompletableFuture<Void> leave(Node node);
}
