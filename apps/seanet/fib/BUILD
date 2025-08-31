COMPILE_DEPS = CORE_DEPS + JACKSON + CLI+ REST + [
    "@joda_time//jar",
	"@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar", 
    "@org_apache_karaf_shell_console//jar", 
    "@concurrent_trees//jar",
    "@servlet_api//jar",	
    "//protocols/pof/pofio:onos-protocols-pof-pofio",    
    '//protocols/pof/api:onos-protocols-pof-api',

	"@libvirt//jar",
	"@jna_osgi//jar",
	"@httpclient_osgi//jar",
	"@httpcore_osgi//jar",
	"@io_netty_netty//jar",

    '//apps/seanet/api:onos-apps-seanet-api',   
    '//apps/routing-api:onos-apps-routing-api',

    "//drivers/default:onos-drivers-default",
     "//pipelines/basic:onos-pipelines-basic",
 
]


osgi_jar (
    karaf_command_packages = [
        "nnnmc.seanet.controller.rib.cli",
        "nnnmc.seanet.controller.fib.cli",
        "nnnmc.seanet.controller.gateway.cli",
    ],
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
    web_context = '/onos/seanet/fib',
    api_title = 'ONOS Fib App API',
    api_version = '1.0',
    api_description = 'REST API for Fib App',
    api_package = 'nnnmc.seanet.controller.rib',
)


BUNDLES = [
	'//apps/seanet/api:onos-apps-seanet-api',
	'//apps/seanet/fib:onos-apps-seanet-fib',
	
]

onos_app (
    title = 'SEANET FIB App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'SEANET FIB App.',
    included_bundles = BUNDLES,
    version = '1.0.5',
)
