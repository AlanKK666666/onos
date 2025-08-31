COMPILE_DEPS = CORE_DEPS + JACKSON + KRYO + [
     "@openflowj//jar",
     "@jackson_core_asl//jar",
     "@jackson_mapper_asl//jar",
     "@jeromq//jar",       
     "@jnacl//jar",
    "//protocols/openflow/api:onos-protocols-openflow-api",
    "//core/store/serializers:onos-core-serializers",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",
    "//protocols/pof/api:onos-protocols-pof-api",
]

BUNDLES = [
    ":onos-drivers-default",
    "@openflowj//jar",
    "@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar",
    "@jeromq//jar",  
    "@jnacl//jar",
    "//protocols/openflow/api:onos-protocols-openflow-api",
    "//protocols/pof/pofio:onos-protocols-pof-pofio",    
    "//protocols/pof/api:onos-protocols-pof-api",
]

osgi_jar_with_tests(
    resources = glob(["src/main/resources/**"]),
    test_deps = TEST_ADAPTERS,
    visibility = ["//visibility:public"],
    deps = COMPILE_DEPS,
)

onos_app(
    app_name = "org.onosproject.drivers",
    category = "Drivers",
    description = "Suite of default drivers.",
    included_bundles = BUNDLES,
    title = "Default Drivers",
    url = "http://onosproject.org",
)
