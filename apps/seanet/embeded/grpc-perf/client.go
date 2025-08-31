package main
 
import (
    "context"
    "log"
    "time"
 
    "google.golang.org/grpc"
	pb "./pb"
)
 
const (
    address     = "0.0.0.0:30003"
)
 
func main() {
    // Set up a connection to the server.
    conn, err := grpc.Dial(address, grpc.WithInsecure())
    if err != nil {
        log.Fatalf("did not connect: %v", err)
    }
    defer conn.Close()
    c := pb.NewCtlServiceClient(conn)
	ctx, cancel := context.WithTimeout(context.Background(), time.Second)
	defer cancel()
	{
		r, err := c.Hello(ctx, &pb.CtlReq{Seq: 2})
		if err != nil {
			log.Fatalf("could not Hello: %v", err)
		}
		log.Printf("Seq: %v", r.Seq)
	}
	{
		stream, err := c.Subscribe(ctx)
		if err != nil {
			log.Fatalf("could not Subscribe: %v", err)
		}

		log.Printf("Send")

		for i := 0; i <= 10; i++ {
			if err := stream.Send(&pb.CtlReq{Seq: 3}); err != nil {
				log.Fatalf("Failed to send a note: %v", err)
			}	
		}

		stream.CloseSend()

		time.Sleep(8 * time.Second)

		log.Printf("end")
	}

    
}
 