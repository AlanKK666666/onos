COMPILE_DEPS = CORE_DEPS + [
    "@minimal_json//jar",
    "//protocols/p4runtime/model:onos-protocols-p4runtime-model",
    "//protocols/p4runtime/api:onos-protocols-p4runtime-api",
    "//drivers/default:onos-drivers-default",

]

osgi_jar(
    deps = COMPILE_DEPS,
)

BUNDLES = [
    "//apps/p4/p4test:onos-apps-p4-p4test",
]

onos_app(
    app_name = "org.onosproject.p4.p4test",
    category = "P4 TEST",
    description = "P4 TEST",
    included_bundles = BUNDLES,
    required_apps = [
       
    ],
    title = "P4 Demo App",
    url = "http://onosproject.org",
)
