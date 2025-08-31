COMPILE_DEPS = CORE_DEPS + JACKSON + CLI+ [
    "@joda_time//jar",
	"@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar", 
    "@org_apache_karaf_shell_console//jar", 
    "@concurrent_trees//jar",
    "@servlet_api//jar",	
    
    '//apps/p4/p4Api:onos-apps-p4-p4Api',   
    '//apps/routing-api:onos-apps-routing-api',	
    "//drivers/default:onos-drivers-default",
    "//pipelines/basic:onos-pipelines-basic",
 
]


osgi_jar (
    karaf_command_packages = [
        "nnnmc.p4.controller.rib.cli",
        "nnnmc.p4.controller.fib.cli",
    ],
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
)


BUNDLES = [
	'//apps/p4/p4Api:onos-apps-p4-p4Api',
	'//apps/p4/p4Fib:onos-apps-p4-p4Fib',
	
]

onos_app (
    title = 'P4 FIB App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'P4 FIB App.',
    included_bundles = BUNDLES,
)