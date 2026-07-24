/*
 * Manager entry point that starts the RMI registry, creates a new shared whiteboard session and launches the manager GUI.
 *
 * Author: ChengYuan Wu
 * Student ID: 1733129
 */
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
public class CreateWhiteBoard {
    public static void main(String[] args) {
        if( args.length != 3 ) {
            System.out.println("Usage: java CreateWhiteBoard <server_ip> <service_name> <manager_username>") ;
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

        String managerName = args[2] ;

        try {
            System.setProperty("java.rmi.server.hostname", serverIP) ;
            IRemoteWhiteBoard server = new RemoteWhiteBoard() ;

            // Build the manager's GUI frame
            WhiteBoardFrame managWhiteBoardFrame = new WhiteBoardFrame(server, managerName, true) ;
            ((RemoteWhiteBoard) server).setManagerFrame(managWhiteBoardFrame) ;

            // Add manager as a client to the server
            IClientService managerClientService = new ClientService(managWhiteBoardFrame) ;
            server.registerClient(managerName, managerClientService) ;

            // Create and bind the RMI registry
            Registry registry = LocateRegistry.createRegistry(rmiPort) ;
            registry.rebind("WhiteBoardService", server) ;
            System.out.println("WhiteBoardService is running on " + serverIP + ":" + rmiPort) ;

            
        } // try
        catch (Exception e) { 
            System.out.println("Error starting WhiteBoardService: " + e.getMessage()) ;
            e.printStackTrace() ; 
        } // catch
    }
}

