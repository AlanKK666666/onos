APPS = [
    "org.onosproject.pof",
]

COMPILE_DEPS = CORE_DEPS + JACKSON + [
    "@minimal_json//jar",
    "//protocols/pof/api:onos-protocols-pof-api",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
    "//drivers/default:onos-drivers-default",
    "//pipelines/basic:onos-pipelines-basic",
    "//core/store/serializers:onos-core-serializers",
    "//apps/seanet/common-util:onos-app-common-util",
]

TEST_DEPS = TEST

osgi_jar_with_tests(
    import_packages = "*,org.onosproject.cli.net",
    test_deps = TEST_DEPS,
    visibility = ["//visibility:public"],
    deps = COMPILE_DEPS,
)

#osgi_jar(
#    deps = COMPILE_DEPS,
#)

BUNDLES = [
    "//apps/seanet/common-util:onos-app-common-util",
    "//apps/seanet/stealth:onos-apps-seanet-stealth",
]

onos_app(
    category = "Traffic Steering",
    description = "SEANET stealth App.",
    included_bundles = BUNDLES,
    required_apps = APPS,
    title = "SEANET stealth App",
    url = "http://onosproject.org",
    version = "2024.7.31.10.34",
)
