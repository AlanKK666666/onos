COMPILE_DEPS = CORE_DEPS + JACKSON + [
    "@jackson_core_asl//jar",
     "@jackson_mapper_asl//jar",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
	'//protocols/pof/api:onos-protocols-pof-api', 
	'//apps/seanet/api:onos-apps-seanet-api',   
]


osgi_jar_with_tests (
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
)

BUNDLES = [
    '//apps/seanet/api:onos-apps-seanet-api',
	'//apps/seanet/performanceTest:onos-apps-seanet-performanceTest',
]

onos_app (
    title = 'SEANET PerformanceTest App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'SEANET PerformanceTest App.',
    included_bundles = BUNDLES,
)