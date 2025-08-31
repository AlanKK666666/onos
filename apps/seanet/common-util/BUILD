COMPILE_DEPS = CORE_DEPS + JACKSON +[
     "@joda_time//jar",
     "@jackson_core_asl//jar",
     "@jackson_mapper_asl//jar",
     "//protocols/pof/pofio:onos-protocols-pof-pofio",
     "//protocols/pof/api:onos-protocols-pof-api",
     "//pipelines/basic:onos-pipelines-basic",
]


osgi_jar_with_tests (
    name = "onos-app-common-util",
    deps = COMPILE_DEPS,
    visibility = ["//visibility:public"],
)