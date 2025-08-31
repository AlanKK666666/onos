COMPILE_DEPS = CORE_DEPS + JACKSON + CLI+ REST+ [
    "@joda_time//jar",
	"@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar", 
    "@org_apache_karaf_shell_console//jar", 
    "@concurrent_trees//jar",
    "@servlet_api//jar",	
    "//protocols/pof/pofio:onos-protocols-pof-pofio",    
    '//protocols/pof/api:onos-protocols-pof-api', 
    
    '//apps/seanet/api:onos-apps-seanet-api',   
    '//apps/routing-api:onos-apps-routing-api',	
 
]


osgi_jar (
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
    web_context = '/onos/app',
)


BUNDLES = [
	'//apps/seanet/api:onos-apps-seanet-api',
	'//apps/seanet/gateway:onos-apps-seanet-gateway',
	
]

onos_app (
    title = 'SEANET Gateway App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'SEANET Gateway App.',
    included_bundles = BUNDLES,
)
