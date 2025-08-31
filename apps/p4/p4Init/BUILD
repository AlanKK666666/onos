COMPILE_DEPS = CORE_DEPS + [
    "@minimal_json//jar",
    "//protocols/p4runtime/model:onos-protocols-p4runtime-model",
    "//protocols/p4runtime/api:onos-protocols-p4runtime-api",
    "//drivers/default:onos-drivers-default",
    "//pipelines/basic:onos-pipelines-basic",
    '//apps/p4/p4Api:onos-apps-p4-p4Api',

]

osgi_jar(
    deps = COMPILE_DEPS,
)

BUNDLES = [
    "//apps/p4/p4Init:onos-apps-p4-p4Init",
]

onos_app(
    app_name = "org.onosproject.p4.p4Init",
    category = "P4 Init",
    description = "P4 Init",
    included_bundles = BUNDLES,
    required_apps = [
       
    ],
    title = "P4 Init App",
    url = "http://onosproject.org",
)
