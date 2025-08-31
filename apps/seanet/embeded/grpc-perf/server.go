package main

import (
	"io"
	"log"
	"net"
	"context"
	"fmt"

 
    "google.golang.org/grpc"
	 pb "./pb"
	"google.golang.org/grpc/reflection"
)

type server struct{}

func (s *server) Hello(ctx context.Context, req *pb.CtlReq) (*pb.CtlResp, error) {
	fmt.Printf("Hello\n") 

    return &pb.CtlResp{Seq: 1, Time: 1, Msg: []byte{1,2,3}}, nil
}

func (s *server) Subscribe(stream pb.CtlService_SubscribeServer) error{

	fmt.Printf("Subscribe\n") 

	for {
		in, err := stream.Recv()
		if err == io.EOF {
			fmt.Printf("EOF\n") 
			return nil
		}
		if err != nil {
			fmt.Printf("nil\n") 
			return err
		}

		//fmt.Printf("%v\n", in.Seq) 
		stream.Send(&pb.CtlResp{Seq: in.Seq, Time: in.Time, Msg: in.Msg});		
	}
}


func main() {
	lis, err := net.Listen("tcp", "0.0.0.0:30003")
	if err != nil {
		log.Fatalf("failed to listen: %v", err)
	}	
    s := grpc.NewServer()
    pb.RegisterCtlServiceServer(s, &server{})
    // Register reflection service on gRPC server.
    reflection.Register(s)
    if err := s.Serve(lis); err != nil {
        log.Fatalf("failed to serve: %v", err)
    }
}
