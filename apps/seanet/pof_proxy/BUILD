load("//tools/build/bazel:variables.bzl", "ONOS_VERSION", "CONTROLLER_VERSION")

genrule(
    name = "pof_proxy",
    srcs = glob([
        "*",
        "src/*",
    ]),
    outs = ["pof_proxy.tar.gz"],
    output_to_bindir = True,
    cmd = "chmod +x $(location build.sh); " +
          "$(location build.sh) $(location pof_proxy.tar.gz)",    
    visibility = ["//visibility:public"],    
)


