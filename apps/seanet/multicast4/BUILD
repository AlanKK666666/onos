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

    "//protocols/p4runtime/model:onos-protocols-p4runtime-model",
    "//protocols/p4runtime/api:onos-protocols-p4runtime-api",
    "//pipelines/basic:onos-pipelines-basic",
    "//drivers/default:onos-drivers-default",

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
	'//apps/seanet/multicast4:onos-apps-seanet-multicast4',
	
]

onos_app (
    title = 'SEANET Multicast App 4.0',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'SEANET Multicast App 4.0.',
    included_bundles = BUNDLES,
)