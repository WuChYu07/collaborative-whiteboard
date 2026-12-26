/*
 * Server-side RMI implementation that manages connected clients, the draw command history and broadcasts whiteboard and chat updates.
 *
 */
import java.rmi.RemoteException ;
import java.rmi.server.UnicastRemoteObject ;
import java.util.* ;
import java.util.concurrent.* ;
import javax.swing.* ;
import java.util.concurrent.atomic.AtomicBoolean ;

public class RemoteWhiteBoard extends UnicastRemoteObject implements IRemoteWhiteBoard {
    private Map<String, IClientService> clients ;
    private List<DrawCommand> cmdHistory ;
    private WhiteBoardFrame managerFrame ;
    private Set<String> pendingUserList ;
    private final Set<String> approvedUsers = ConcurrentHashMap.newKeySet() ;
    private boolean managerRegistered = false ;

    public RemoteWhiteBoard() throws RemoteException {
        super();
        clients = new ConcurrentHashMap<>() ;
        cmdHistory = new CopyOnWriteArrayList<>() ;
        pendingUserList = ConcurrentHashMap.newKeySet() ;
    }

    public void setManagerFrame(WhiteBoardFrame managerFrame) {
        this.managerFrame = managerFrame ;
    }

    @Override
    public boolean requestJoin(String username) throws RemoteException {
        // Check if username already exists
        if( clients.containsKey(username) || !pendingUserList.add(username) ) return false ;

        // Ask Manager for approval and return the result
        final AtomicBoolean isApproved = new AtomicBoolean(false) ;

        try {
            SwingUtilities.invokeAndWait(() -> {
                int response = JOptionPane.showConfirmDialog(
                    managerFrame,
                    "User '" + username + "' wants to share your whiteboard. Approve?",
                    "Join Request",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE
                ) ;
                isApproved.set(response == JOptionPane.YES_OPTION);
            }) ;
        } // try 
        catch ( Exception e ) {
            System.out.println( "Error showing join request dialog: " + e.getMessage() ) ;
            return false ; 
        } // catch
        finally {
            // Only pending while the dialog is open, so a user who was approved but lost the connection can ask again
            pendingUserList.remove(username) ;
        } // finally

        if( isApproved.get() ) approvedUsers.add(username) ;

        return isApproved.get() ;
    }

    @Override
    public void broadcastDrawCMD(DrawCommand command) throws RemoteException {
        // Add the new command to history
        cmdHistory.add(command) ;

        // Broadcast the new command to all clients
        for( Map.Entry<String, IClientService> client : clients.entrySet() ){
            IClientService clientService = client.getValue() ;
            try {
                clientService.updateBoard(command) ;
            } // try
            catch ( RemoteException e ) {
                // if RemoteException occurs, print error and remove the client
                System.out.println( "Error broadcasting to client '" + client.getKey() + "': " + e.getMessage() ) ;
                removeClient(client.getKey()) ;
            } // catch
        } // for
    }

    @Override
    public void terminateBoard() throws RemoteException {
        // Notify all clients about the termination and clear the clients and history on server side
        System.out.println("The manager is closing the whiteboard, notifying all clients.") ;

        for( Map.Entry<String, IClientService> entry : clients.entrySet() ) {
            IClientService clientService = entry.getValue() ;
            try {
                clientService.notifyDisconnection("The Manager has closed the whiteboard. The Board will now terminate.") ;
            } // try
            catch ( RemoteException e ) {
                System.out.println( "Error notifying client '" + entry.getKey() + "': " + e.getMessage() ) ;
            } // catch
        } // for

        clients.clear() ;
        cmdHistory.clear() ;
    }
    
    @Override
    public void registerClient( String username, IClientService clientService ) throws RemoteException {
        // The first registration is the manager; everyone else needs approval first.
        synchronized( this ) {
            if( managerRegistered && !approvedUsers.remove(username) )
                throw new RemoteException( "Join request for '" + username + "' was not approved." ) ;
            managerRegistered = true ;
        } // synchronized
        clients.put(username, clientService ) ;
        // Send the new user list to everyone; the new client gets the board itself with getBoardState()
        updateUserList() ;
    }

    @Override
    public void kickClient( String username ) throws RemoteException {
        IClientService clientService = clients.get(username) ;
        if ( clientService != null ) {
            try {
                clientService.notifyDisconnection("You are kicked out by manager!") ;
            } // try
            catch ( RemoteException e ){
                System.out.println( "Error notifying client '" + username + "': " + e.getMessage() ) ;
            } // catch
            finally {
                removeClient(username) ;
            } // finally
        } // if
    }

    @Override
    public List<DrawCommand> getBoardState() throws RemoteException {
        return new ArrayList<>(cmdHistory) ;
    }

    @Override
    public void removeClient( String username ) throws RemoteException {
        IClientService removedClient = clients.remove(username) ;
        if ( removedClient != null ) {
            System.out.println("Client '" + username + "' has been removed from the whiteboard session.") ;
            updateUserList() ;
        } // if
        
    }

    @Override
    public void updateUserList() throws RemoteException {
        String [] userList = clients.keySet().toArray(new String[0]) ;
        for( Map.Entry<String, IClientService> client : clients.entrySet() ) {
            IClientService clientService = client.getValue() ;
            try{
                clientService.updateUserList(userList) ;
            } // try
            catch ( RemoteException e ) {
                System.out.println( "Error updating user list for client '" + client.getKey() + "': " + e.getMessage() ) ;
                removeClient(client.getKey()) ;
            } // catch
        } // for
    }

    @Override
    public void newWhiteBoard() throws RemoteException {
        cmdHistory.clear() ;
        for( Map.Entry<String, IClientService> client : clients.entrySet() ) {
            IClientService clientService = client.getValue() ;
            try {
                clientService.clearBoard() ;
                clientService.notifyMessage("Manager has created a new whiteboard. Your board has been cleared.") ;
            } // try
            catch( RemoteException e ) {
                System.out.println( "Error clearing board for a client: " + e.getMessage() ) ;
                removeClient(client.getKey()) ;
            } // catch
        } // for
    }

    @Override
    public void loadWhiteBoard( List<DrawCommand> history ) throws RemoteException {
        cmdHistory.clear() ;
        cmdHistory.addAll(history) ;
        for( Map.Entry<String, IClientService> client : clients.entrySet() ) {
            IClientService clientService = client.getValue() ;
            try {
                // Clear the client's board first
                clientService.clearBoard() ;
                clientService.notifyMessage("Manager has loaded a whiteboard. Your board has been updated.") ;

                // Then send all commands in history to the client
                for( DrawCommand cmd : cmdHistory ) {
                    clientService.updateBoard(cmd) ;
                } // for
            } // try
            catch ( RemoteException e ) {
                System.out.println( "Error loading board for a client: " + e.getMessage() ) ;
                removeClient(client.getKey()) ;
            } // catch
        } // for
    }

    @Override
    public void broadcastChatMessage(String username, String message) throws RemoteException {
        // Server receives a chat message from a client and broadcasts it to all clients (including the sender)
        for( Map.Entry<String, IClientService> client : clients.entrySet() ) {
            IClientService clientService = client.getValue() ;
            try {
                clientService.receiveChatMessage(username, message) ;
            } // try
            catch ( RemoteException e ) {
                System.out.println( "Error broadcasting chat message to client '" + client.getKey() + "': " + e.getMessage() ) ;
                removeClient(client.getKey()) ;
            } // catch
        } // for
    }
}