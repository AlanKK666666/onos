COMPILE_DEPS = CORE_DEPS + JACKSON + CLI+ REST+ [
    "@joda_time//jar",
	"@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar", 
    "@org_apache_karaf_shell_console//jar", 
    "@concurrent_trees//jar",
    "@servlet_api//jar",	
    "//protocols/pof/pofio:onos-protocols-pof-pofio",    
    "//core/store/serializers:onos-core-serializers", 
    "//core/common:onos-core-common",  
    '//protocols/pof/api:onos-protocols-pof-api', 
    
    '//apps/seanet/api:onos-apps-seanet-api',   
    '//apps/routing-api:onos-apps-routing-api',	
 
]


osgi_jar (
    karaf_command_packages = [
        "nnnmc.seanet.controller.rib.cli",
    ],
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
)


BUNDLES = [
	'//apps/seanet/api:onos-apps-seanet-api',
	'//apps/seanet/seanetmedia:onos-apps-seanet-seanetmedia',
	
]

onos_app (
    title = 'SEANetMedia  App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'SEANetMedia 1.0.',
    included_bundles = BUNDLES,
)