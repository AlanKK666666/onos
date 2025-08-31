APPS = [
    "org.onosproject.pof",
]

COMPILE_DEPS = CORE_DEPS + JACKSON + CLI + REST+ [
    "@joda_time//jar",
	"@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar",
    "@org_apache_karaf_shell_console//jar",
    "@concurrent_trees//jar",
    "@servlet_api//jar",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
    '//protocols/pof/api:onos-protocols-pof-api',
    "//pipelines/basic:onos-pipelines-basic",
    "//core/common:onos-core-common-native",
    "//apps/seanet/common-util:onos-app-common-util",
]

TEST_DEPS = TEST + [
    "//core/api:onos-api-tests",
    "//core/common:onos-core-common-tests",
    "@slf4j_api//jar",
    "@slf4j_jdk14//jar",
]

osgi_jar_with_tests (
    test_deps = TEST_DEPS,
    deps = COMPILE_DEPS,
	import_packages = '*,org.onosproject.cli.net',
)

BUNDLES = [
    "//apps/seanet/common-util:onos-app-common-util",
	"//apps/seanet/netconf-sync:onos-apps-seanet-netconf-sync",
]

onos_app (
    title = 'SEANET NetconfSync App',
    category = 'SEANET APP',
    url = 'http://onosproject.org',
    description = 'SEANET NetconfSync App.',
    included_bundles = BUNDLES,
    required_apps = APPS,
    version = '2024.5.20.1411',
)