run tests

cd onos_dev2

bazel test //protocols/pof/pofio:src/test/java/org/onosproject/floodlightpof/util/U8Test

bazel test //protocols/pof/pofio:src/test/java/org/onosproject/floodlightpof/util/U8Test-coverage

bazel test //protocols/pof/pofio:all