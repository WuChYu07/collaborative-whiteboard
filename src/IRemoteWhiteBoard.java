/*
 * Defines the server-side RMI interface that exposes whiteboard session, drawing and chat operations to remote clients.
 *
 * Author: ChengYuan Wu
 * Student ID: 1733129
 */
import java.rmi.Remote ;
import java.rmi.RemoteException ;
import java.util.List ;

public interface IRemoteWhiteBoard extends Remote {
    // Client request to join the whiteboard session, server will ask manager for approval and return the result
    boolean requestJoin( String username ) throws RemoteException ;

    // Server register the client service for callback and add the client to the user list
    void registerClient( String username, IClientService client ) throws RemoteException ;

    // Server remove the client from the user list and unregister the client service
    void removeClient( String username ) throws RemoteException ;

    // Manager kick a client out of the session, server will remove the client and send disconnection notification to the client
    void kickClient( String username ) throws RemoteException ;

    // Server send the current whiteboard state (history of draw commands) to the client
    List<DrawCommand> getBoardState() throws RemoteException ;

    // Manager clear the whiteboard, server will clear the history and notify all clients to clear their board
    void terminateBoard() throws RemoteException ;

    // Manager create a new whiteboard, server will clear the history and notify all clients to clear their board
    void newWhiteBoard() throws RemoteException ;

    // Server load a whiteboard state from history, this can be used for loading saved whiteboard or undo/redo functionality
    void loadWhiteBoard( List<DrawCommand> history ) throws RemoteException ;
    
    // Server broadcast a new draw command to all clients, this will be called by clients when they perform a drawing action
    void broadcastDrawCMD(DrawCommand command) throws RemoteException ;

    // Server broadcast a chat message to all clients, this will be called by clients when they send a chat message
    void updateUserList() throws RemoteException ;

    // Server broadcast a chat message to all clients, this will be called by clients when they send a chat message
    void broadcastChatMessage(String username, String message) throws RemoteException ;
}