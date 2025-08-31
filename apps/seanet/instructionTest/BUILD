COMPILE_DEPS = CORE_DEPS + JACKSON + [
    "@jackson_core_asl//jar",
     "@jackson_mapper_asl//jar",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
	'//protocols/pof/api:onos-protocols-pof-api',  
]


osgi_jar_with_tests (
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
)

BUNDLES = [
	'//apps/seanet/instructionTest:onos-apps-seanet-instructionTest',
	
]

onos_app (
    title = 'SENET instructionTest App',
    category = 'Test App',
    url = 'http://onosproject.org',
    description = 'SENET instructionTest App.',
    included_bundles = BUNDLES,
)