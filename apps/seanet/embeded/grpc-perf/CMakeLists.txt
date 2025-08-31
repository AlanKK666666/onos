cmake_minimum_required(VERSION 2.8)

project(app C CXX)

set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -Wall -O2 -std=c++11")
set(CMAKE_CXX_STANDARD_LIBRARIES "-static-libgcc -static-libstdc++ ${CMAKE_CXX_STANDARD_LIBRARIES}") 

# This branch assumes that gRPC and all its dependencies are already installed
# on this system, so they can be located by find_package().

# Find Protobuf installation
# Looks for protobuf-config.cmake file installed by Protobuf's cmake installation.
set(protobuf_MODULE_COMPATIBLE TRUE)
find_package(Protobuf CONFIG REQUIRED)
message(STATUS "Using protobuf ${protobuf_VERSION}")

set(_PROTOBUF_LIBPROTOBUF protobuf::libprotobuf)
set(_PROTOBUF_PROTOC $<TARGET_FILE:protobuf::protoc>)

# Find gRPC installation
# Looks for gRPCConfig.cmake file installed by gRPC's cmake installation.
find_package(gRPC CONFIG REQUIRED)
message(STATUS "Using gRPC ${gRPC_VERSION}")

set(_GRPC_GRPCPP_UNSECURE gRPC::grpc++_unsecure)
set(_GRPC_CPP_PLUGIN_EXECUTABLE $<TARGET_FILE:gRPC::grpc_cpp_plugin>)


# Proto file
get_filename_component(app_proto "ctl.proto" ABSOLUTE)
get_filename_component(app_proto_path "${app_proto}" PATH)

# Generated sources
set(app_proto_srcs "${CMAKE_CURRENT_BINARY_DIR}/ctl.pb.cc")
set(app_proto_hdrs "${CMAKE_CURRENT_BINARY_DIR}/ctl.pb.h")
set(app_grpc_srcs "${CMAKE_CURRENT_BINARY_DIR}/ctl.grpc.pb.cc")
set(app_grpc_hdrs "${CMAKE_CURRENT_BINARY_DIR}/ctl.grpc.pb.h")
add_custom_command(
      OUTPUT "${app_proto_srcs}" "${app_proto_hdrs}" "${app_grpc_srcs}" "${app_grpc_hdrs}"
      COMMAND ${_PROTOBUF_PROTOC}
      ARGS --grpc_out "${CMAKE_CURRENT_BINARY_DIR}"
        --cpp_out "${CMAKE_CURRENT_BINARY_DIR}"
        -I "${app_proto_path}"
        --plugin=protoc-gen-grpc="${_GRPC_CPP_PLUGIN_EXECUTABLE}"
        "${app_proto}"
      DEPENDS "${app_proto}")

# Include generated *.pb.h files
include_directories("${CMAKE_CURRENT_BINARY_DIR}")

# Targets 
foreach(_target
  client server asyncclient asyncserver)
  add_executable(${_target} "${_target}.cc"
    ${app_proto_srcs}
    ${app_grpc_srcs})
  target_link_libraries(${_target}
    ${_GRPC_GRPCPP_UNSECURE}
    ${_PROTOBUF_LIBPROTOBUF})
endforeach()