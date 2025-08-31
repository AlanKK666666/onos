APPS = [
    "org.onosproject.pof",
]

COMPILE_DEPS = CORE_DEPS + JACKSON + [
    "@minimal_json//jar",
    "//protocols/pof/api:onos-protocols-pof-api",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
    "//apps/seanet/common-util:onos-app-common-util",
]

#osgi_jar(
#    deps = COMPILE_DEPS,
#)

TEST_DEPS = TEST

osgi_jar_with_tests(
    import_packages = "*,org.onosproject.cli.net",
    test_deps = TEST_DEPS,
    visibility = ["//visibility:public"],
    deps = COMPILE_DEPS,
)

BUNDLES = [
    "//apps/seanet/common-util:onos-app-common-util",
    "//apps/seanet/idp:onos-apps-seanet-idp",
]

onos_app(
    app_name = "org.onosproject.idp",
    category = "Traffic Engineering",
    description = "idp Application",
    included_bundles = BUNDLES,
    required_apps = APPS,
    title = "SEANET idp App",
    url = "http://onosproject.org",
    version = "2024.7.3.16.52",
)
