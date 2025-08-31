APPS = [
    "org.onosproject.hostprovider",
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
     karaf_command_packages = [
            "nnnmc.seanet.controller.iproute.cli.ping",
            "nnnmc.seanet.controller.iproute.cli.rib",
    ],
    test_deps = TEST_DEPS,
    deps = COMPILE_DEPS,
	import_packages = '*,org.onosproject.cli.net',
    web_context = '/onos/seanet/ip-route',
    api_title = 'ONOS IpRoute App API',
    api_version = '1.0',
    api_description = 'REST API for IpRoute App',
    api_package = 'nnnmc.seanet.controller.iproute',
)

BUNDLES = [
    "//apps/seanet/common-util:onos-app-common-util",
	"//apps/seanet/ip-route:onos-apps-seanet-ip-route",
]

onos_app (
    title = 'SEANET IpRoute App',
    category = 'Traffic Steering',
    url = 'http://onosproject.org',
    description = 'SEANET IpRoute App.',
    included_bundles = BUNDLES,
    required_apps = APPS,
    version = '2024.8.21.1001',
)