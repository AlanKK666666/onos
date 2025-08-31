COMPILE_DEPS = COMPILE + JACKSON + [
    "@javax_ws_rs_api//jar",
    "@jersey_server//jar",
    "@jersey_hk2//jar",
]

osgi_jar(
    name = "seanet-utils",
    visibility = ["//visibility:public"],
    deps = COMPILE_DEPS,
)
