COMPILE_DEPS = CORE_DEPS + JACKSON +CLI+METRICS+[
    "@joda_time//jar",
	"@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar", 
    "@org_apache_karaf_shell_console//jar", 
    "@concurrent_trees//jar",
    "@servlet_api//jar",
    
    "//utils/rest:onlab-rest",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
	'//protocols/pof/api:onos-protocols-pof-api', 
	'//apps/seanet/api:onos-apps-seanet-api',   
]


osgi_jar(
    karaf_command_packages = [
        "org.onosproject.cli",
        "org.onosproject.cli.app",
        "org.onosproject.cli.cfg",
        "org.onosproject.cli.net",
        "org.onosproject.cli.security",
    ],

    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
)

BUNDLES = [
    '//apps/seanet/api:onos-apps-seanet-api',
	'//apps/seanet/dynamicRoutingTest:onos-apps-seanet-dynamicRoutingTest',
]

onos_app (
    title = 'SEANET DynamicRoutingTest App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'SEANET DynamicRoutingTest App.',
    included_bundles = BUNDLES,
)