COMPILE_DEPS = CORE_DEPS + JACKSON + CLI+ REST+ [
    "@joda_time//jar",
	"@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar", 
    "@org_apache_karaf_shell_console//jar", 
    "@concurrent_trees//jar",
    "@servlet_api//jar",	
    "//protocols/pof/pofio:onos-protocols-pof-pofio",    
    '//protocols/pof/api:onos-protocols-pof-api', 

]


osgi_jar (
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
)


BUNDLES = [
	'//apps/seanet/arpproxy:onos-apps-seanet-arpproxy',
	
]

onos_app (
    title = 'SEANET Proxy ARP/NDP App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'Proxy ARP/NDP application.',
    included_bundles = BUNDLES,
)

