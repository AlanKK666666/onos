#include "ctl.grpc.pb.h"

#include <grpcpp/grpcpp.h>

#include <vector>
#include <mutex>
#include <thread>
#include <algorithm>

class CtlServerService final : public controller::CtlService::Service {
public:    

    grpc::Status Subscribe(grpc::ServerContext * context,
                                   grpc::ServerReaderWriter<controller::CtlResp, controller::CtlReq> * stream) override {
        
        std::cout << "Subscribe" << std::endl;                                       

        controller::CtlReq request;
        while(stream->Read(&request)) {
            //std::cout << "seq = " << request.seq() << std::endl;
            controller::CtlResp resp;
            resp.set_seq(request.seq());
            resp.set_time(request.time());
            resp.set_msg(request.msg());
            stream->Write(resp);
        }
        return grpc::Status::OK;
    }

private:
    
};

int main()
{
    //Create an instance of our service implementation
    CtlServerService serverService;
    //Create an instance of the factory ServerBuilder class.
    grpc::ServerBuilder builder;
    std::unique_ptr<grpc::Server> server;
    std::string address("0.0.0.0:30003");

    builder.SetDefaultCompressionAlgorithm(GRPC_COMPRESS_NONE);
    builder.SetMaxSendMessageSize(std::numeric_limits<int>::max());
    builder.SetMaxReceiveMessageSize(std::numeric_limits<int>::max());

    //Specify the address and port we want to use to listen for client requests using the builder’s AddListeningPort() method.
    builder.AddListeningPort(address, grpc::InsecureServerCredentials());
    //Register our service implementation with the builder.
    builder.RegisterService(&serverService);
    //Call BuildAndStart() on the builder to create and start an RPC server for our service.
    server = builder.BuildAndStart();
    std::cout << "server started, listening on " << address << std::endl;

    //Call Wait() on the server to do a blocking wait until process is killed or Shutdown() is called.
    server->Wait();
}