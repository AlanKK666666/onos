package org.onosproject.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.commons.lang3.StringUtils;
import org.apache.karaf.shell.api.action.Action;
import org.apache.karaf.shell.api.action.Option;
import org.onlab.osgi.DefaultServiceDirectory;
import org.onlab.osgi.ServiceNotFoundException;
import org.onosproject.codec.CodecContext;
import org.onosproject.codec.CodecService;
import org.onosproject.codec.JsonCodec;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.net.Annotations;
import org.onosproject.net.DefaultAnnotations;
import org.onosproject.net.region.IRegionCommandAgent;
import org.onosproject.security.AuditService;
import org.slf4j.Logger;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.slf4j.LoggerFactory.getLogger;

/**
 * <pre>
 * 同步中心控制器cli命令到区域控制器的cli抽象类，需要同步cli命令到区域控制器的所有命令需要继承该抽象类，
 *
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.1.0.0
 **/
public abstract class AbstractRegionShellCommand implements Action, CodecContext {
    /**
     * logger
     */
    protected static final Logger LOGGER = getLogger(AbstractRegionShellCommand.class);

    private final ObjectMapper mapper = new ObjectMapper();

    private Map<String, String> cliReplies;

    @Option(name = "-j", aliases = "--json", description = "Output JSON",
            required = false, multiValued = false)
    private boolean json = false;

    /**
     * Returns the reference to the implementation of the specified service.
     *
     * @param serviceClass service class
     * @param <T>          type of service
     * @return service implementation
     * @throws org.onlab.osgi.ServiceNotFoundException if service is unavailable
     */
    public static <T> T get(Class<T> serviceClass) {
        return DefaultServiceDirectory.getService(serviceClass);
    }

    /**
     * Returns application ID for the CLI.
     *
     * @return command-line application identifier
     */
    protected ApplicationId appId() {
        return get(CoreService.class)
                .registerApplication("org.onosproject.cli");
    }

    /**
     * Prints the arguments using the specified format.
     *
     * @param format format string; see {@link String#format}
     * @param args   arguments
     */
    public void print(String format, Object... args) {
        System.out.println(String.format(format, args));
    }

    /**
     * Prints the arguments using the specified format to error stream.
     *
     * @param format format string; see {@link String#format}
     * @param args   arguments
     */
    public void error(String format, Object... args) {
        System.err.println(String.format(format, args));
    }

    /**
     * Produces a string image of the specified key/value annotations.
     *
     * @param annotations key/value annotations
     * @return string image with ", k1=v1, k2=v2, ..." pairs
     */
    public static String annotations(Annotations annotations) {
        if (annotations == null) {
            annotations = DefaultAnnotations.EMPTY;
        }
        StringBuilder sb = new StringBuilder();
        Set<String> keys = new TreeSet<>(annotations.keys());
        for (String key : keys) {
            sb.append(", ").append(key).append('=').append(annotations.value(key));
        }
        return sb.toString();
    }

    /**
     * Produces a string image of the specified key/value annotations.
     * Excludes the keys in the given Set.
     *
     * @param annotations  key/value annotations
     * @param excludedKeys keys not to add in the resulting string
     * @return string image with ", k1=v1, k2=v2, ..." pairs
     */
    public static String annotations(Annotations annotations, Set<String> excludedKeys) {
        StringBuilder sb = new StringBuilder();
        Set<String> keys = new TreeSet<>(annotations.keys());
        keys.removeAll(excludedKeys);
        for (String key : keys) {
            sb.append(", ").append(key).append('=').append(annotations.value(key));
        }
        return sb.toString();
    }

    /**
     * Produces a JSON object from the specified key/value annotations.
     *
     * @param mapper      ObjectMapper to use while converting to JSON
     * @param annotations key/value annotations
     * @return JSON object
     */
    public static ObjectNode annotations(ObjectMapper mapper, Annotations annotations) {
        ObjectNode result = mapper.createObjectNode();
        for (String key : annotations.keys()) {
            result.put(key, annotations.value(key));
        }
        return result;
    }

    /**
     * Indicates whether JSON format should be output.
     *
     * @return true if JSON is requested
     */
    protected boolean outputJson() {
        return json;
    }

    @Override
    public final Object execute() throws Exception {
        try {
            String cmd = auditCommand();
            if (StringUtils.isNotEmpty(cmd)) {
                IRegionCommandAgent agent = get(IRegionCommandAgent.class);
                cliReplies = agent.executeRemote(cmd);
            }
            doExecute();
        } catch (ServiceNotFoundException e) {
            error(e.getMessage());
        }
        return null;
    }

    // Handles auditing
    private String auditCommand() {
        AuditService auditService = get(AuditService.class);
        if (auditService != null && auditService.isAuditing()) {
            // FIXME: Compose and log audit message here; this is a hack
            String user = "foo"; // FIXME
            String cmd  = Thread.currentThread().getName().substring(5);
            String action = "{\"command\" : \"" + cmd + "\"}";
            auditService.logUserAction(user, action);
            return cmd;
        }
        return "";
    }

    /**
     * Body of the shell command.
     *
     * @throws Exception thrown when problem is encountered
     */
    protected abstract void doExecute() throws Exception;

    @Override
    public ObjectMapper mapper() {
        return mapper;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> JsonCodec<T> codec(Class<T> entityClass) {
        return get(CodecService.class).getCodec(entityClass);
    }

    @Override
    public <T> T getService(Class<T> serviceClass) {
        return get(serviceClass);
    }

    /**
     * Generates a Json representation of an object.
     *
     * @param entity      object to generate JSON for
     * @param entityClass class to format with - this chooses which codec to use
     * @param <T>         Type of the object being formatted
     * @return JSON object representation
     */
    public <T> ObjectNode jsonForEntity(T entity, Class<T> entityClass) {
        return codec(entityClass).encode(entity, this);
    }

    /**
     * 获取cli从代理在所有在线的区域控制器的执行结果回显
     * @return  回显
     */
    public Map<String, String> getCliReplies() {
        return cliReplies;
    }
}
