COMPILE_DEPS = CORE_DEPS + NETTY + [
    "@io_netty_netty//jar",
    "@jackson_core_asl//jar",
    "@jackson_mapper_asl//jar",
    "@com_google_guava_guava_testlib//jar",
]

osgi_jar_with_tests(
    deps = COMPILE_DEPS,
    visibility = ["//visibility:public"],
)
