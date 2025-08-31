APPS = [
    "org.onosproject.pof",
]

COMPILE_DEPS = CORE_DEPS + CLI+ JACKSON +REST+ [
    "@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar",
    "@org_apache_karaf_shell_console//jar",
    "@concurrent_trees//jar",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
    '//protocols/pof/api:onos-protocols-pof-api',
    '//apps/seanet/api:onos-apps-seanet-api',
    "//pipelines/basic:onos-pipelines-basic",
    "//core/store/serializers:onos-core-serializers",
    "//core/common:onos-core-common",
    "//apps/seanet/common-util:onos-app-common-util",
]

TEST_DEPS = TEST

osgi_jar_with_tests (
    test_deps = TEST_DEPS,
    deps = COMPILE_DEPS,
    import_packages = '*,org.onosproject.cli.net',
    suppress_checkstyle = True,
)

BUNDLES = [
    '//apps/seanet/api:onos-apps-seanet-api',
    "//apps/seanet/highRel:onos-apps-seanet-highRel",
]

onos_app(
    title = "SEANET HighRel App",
    category = "SEANET highRel",
    url = "http://onosproject.org",
    description = "seanet highRel app",
    included_bundles = BUNDLES,
    required_apps = APPS,
    version = '2024.4.23.1051',
)
