/*
 * Defines the client-side RMI callback interface used by the server to push board, user list and chat updates to each client.
 *
 * Author: ChengYuan Wu
 * Student ID: 1733129
 */
import java.rmi.Remote ;
import java.rmi.RemoteException ;

public interface IClientService extends Remote {
    // Server notify client to update the whiteboard with the new draw command
    void updateBoard(DrawCommand command) throws RemoteException ;

    // Server notify client to update the user list on client GUI
    void updateUserList(String[] users) throws RemoteException ;

    /// receive chat message from server and display on client GUI
    void receiveChatMessage(String username, String message) throws RemoteException ;

    // Server notify client that they have been disconnected and shut down the client application
    void notifyDisconnection(String message) throws RemoteException ;

    // Server notify client to clear board and clear history on client side
    void clearBoard() throws RemoteException ;

    // Server send notification message to client
    void notifyMessage(String message) throws RemoteException ;
}
