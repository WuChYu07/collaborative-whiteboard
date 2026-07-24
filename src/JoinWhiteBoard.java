/*
 * Client entry point that looks up the remote whiteboard service, requests to join the session and launches the client GUI once approved.
 *
 * Author: ChengYuan Wu
 * Student ID: 1733129
 */
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;

public class JoinWhiteBoard {
    public static void main(String[] args) {
        if( args.length != 3 ) {
            System.out.println("Usage: java JoinWhiteBoard <server_ip> <rmi_port> <username>") ;
            System.exit(1) ;
        } // if

        String serverIP = args[0] ;

        int rmiPort = 0 ;
        try {
            rmiPort = Integer.parseInt(args[1]) ;
        } // try
        catch (NumberFormatException e) {
            System.out.println("Invalid RMI port number: " + args[1]) ;
            System.exit(1) ;
        } // catch

        String username = args[2] ;

        try {
            // link to RMI registry and lookup the remote whiteboard service
            Registry registry = LocateRegistry.getRegistry(serverIP, rmiPort) ;
            IRemoteWhiteBoard server = (IRemoteWhiteBoard) registry.lookup("WhiteBoardService") ;

            // request to join the whiteboard session
            boolean isApproved = server.requestJoin(username) ;
            
            if (isApproved) {
                System.out.println("Join request approved. Connecting to the whiteboard...") ;

                // Create the client's GUI frame
                WhiteBoardFrame clientFrame = new WhiteBoardFrame(server, username, false) ;

                // Create the client's service implementation and register with the server
                IClientService clientService = new ClientService(clientFrame) ;
                server.registerClient(username, clientService) ;

                // Load the current board state from the server and display it on the client's canvas
                List<DrawCommand> history = server.getBoardState() ;
                clientFrame.getCanvas().loadHistory(history) ;
            } // if
            else {
                System.out.println("Join request denied by the manager. Exiting...") ;
                System.exit(0) ;
            } // else
        } // try 
        catch ( java.rmi.ConnectException e ) {
            // RMI registry not found at the specified IP and port, or server is not running
            System.out.println("\n[Connection Error] Unable to connect to the WhiteBoard Server.") ;
            System.out.println("Please check if the Server IP (" + serverIP + ") and RMI Port (" + rmiPort + ") are correct, or ensure the Server is running.") ;
            System.exit(1) ;

        } // catch
        catch (Exception e) { 
            System.out.println("Error connecting to WhiteBoardService: " + e.getMessage()) ;
            System.exit(1) ;
        } // catch
    }
}