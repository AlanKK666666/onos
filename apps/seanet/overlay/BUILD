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
    "//core/common:onos-core-common-native",
    "//apps/seanet/common-util:onos-app-common-util",
    "//core/store/serializers:onos-core-serializers-native",
]


BUNDLES = [
	"//apps/seanet/overlay:onos-apps-seanet-overlay",
	"//apps/seanet/common-util:onos-app-common-util",
]

TEST_DEPS = TEST

osgi_jar_with_tests(
    karaf_command_packages = [
        "nnnmc.seanet.overlay.cli",
    ],
    test_deps = TEST_DEPS,
    deps = COMPILE_DEPS,
	import_packages = '*,org.onosproject.cli.net'
)

onos_app(
    app_name = "org.onosproject.overlay",
    category = "Traffic Engineering",
    description = "Overlay Routing Application",
    title = "SEANet Overlay",
    url = "http://onosproject.org",
    included_bundles = BUNDLES,
    required_apps = APPS,
    version = '2024.5.17',
)
