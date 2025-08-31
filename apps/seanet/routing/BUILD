COMPILE_DEPS = CORE_DEPS + CLI+ JACKSON +REST+ [
    "@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar", 
    "@org_apache_karaf_shell_console//jar", 
    "@concurrent_trees//jar", 
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
    "//core/store/serializers:onos-core-serializers", 
    "//core/common:onos-core-common",  
    '//protocols/pof/api:onos-protocols-pof-api', 
    
    '//apps/seanet/api:onos-apps-seanet-api',    
          
]


osgi_jar_with_tests (
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
)

BUNDLES = [
	'//apps/seanet/api:onos-apps-seanet-api',
	'//apps/seanet/routing:onos-apps-seanet-routing',     
]

onos_app (
    title = 'SEANET Routing App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'SEANET Routing App.',
    included_bundles = BUNDLES,
    version = '1.0.4',
)



