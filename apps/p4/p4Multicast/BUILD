COMPILE_DEPS = CORE_DEPS + CLI+ JACKSON +REST+ [
    "@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar", 
    "@org_apache_karaf_shell_console//jar", 
    "@concurrent_trees//jar", 
    "//core/store/serializers:onos-core-serializers", 
    "//core/common:onos-core-common",  
    
    '//apps/p4/p4Api:onos-apps-p4-p4Api',  
    "//drivers/default:onos-drivers-default",
    "//pipelines/basic:onos-pipelines-basic",  
          
]


osgi_jar_with_tests (
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
)

BUNDLES = [
	'//apps/p4/p4Api:onos-apps-p4-p4Api',
	'//apps/p4/p4Multicast:onos-apps-p4-p4Multicast',
]

onos_app (
    title = 'P4 Multicast App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'P4 Multicast App.',
    included_bundles = BUNDLES,
)



