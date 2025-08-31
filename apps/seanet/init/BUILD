APPS = [
    "org.onosproject.pof",
]

COMPILE_DEPS = CORE_DEPS + JACKSON + [
    "@jackson_core_asl//jar",
     "@jackson_mapper_asl//jar",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
	'//protocols/pof/api:onos-protocols-pof-api', 
    "//apps/seanet/common-util:onos-app-common-util",
    "//pipelines/basic:onos-pipelines-basic",
]

TEST_DEPS = TEST

osgi_jar_with_tests (
    deps = COMPILE_DEPS,
    test_deps = TEST_DEPS,
    import_packages = '*,org.onosproject.cli.net',
)

BUNDLES = [
	'//apps/seanet/init:onos-apps-seanet-init',
	"//apps/seanet/common-util:onos-app-common-util",
]

onos_app (
    title = 'SEANET Init App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'SEANET Init App.',
    included_bundles = BUNDLES,
    required_apps = APPS,
    version = '2024.8.23.1505',
)