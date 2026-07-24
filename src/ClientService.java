/*
 * Client-side RMI callback object that receives server events and dispatches the corresponding GUI updates on the Swing thread.
 *
 * Author: ChengYuan Wu
 * Student ID: 1733129
 */
import java.rmi.RemoteException ;
import java.rmi.server.UnicastRemoteObject ;
import javax.swing.* ;

public class ClientService extends UnicastRemoteObject implements IClientService {
    private WhiteBoardFrame guiFrame ;

    public ClientService(WhiteBoardFrame guiFrame) throws RemoteException {
        super() ;
        this.guiFrame = guiFrame ;
    }

    @Override
    public void updateBoard(DrawCommand command) throws RemoteException {
        // updateBoard to GUI
        SwingUtilities.invokeLater( () -> guiFrame.getCanvas().addShape(command) ) ;
    }

    @Override
    public void updateUserList(String[] users) throws RemoteException {
        // updateUserList to GUI
        SwingUtilities.invokeLater( () -> guiFrame.updateUserListUI(users) ) ;

    }
    
    @Override
    public void notifyDisconnection(String message) throws RemoteException {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(guiFrame, message, "Disconnected", JOptionPane.WARNING_MESSAGE) ;
            System.exit(0) ;
        }) ;
    }

    @Override
    public void receiveChatMessage(String username, String message) throws RemoteException{
        SwingUtilities.invokeLater( () -> guiFrame.addChatMessage(username, message) ) ;
    }

    @Override
    public void clearBoard() throws RemoteException {
        SwingUtilities.invokeLater( () -> guiFrame.getCanvas().clear() ) ;
    }

    @Override
    public void notifyMessage(String message) throws RemoteException {
        SwingUtilities.invokeLater( () -> JOptionPane.showMessageDialog(guiFrame, message) ) ;
    }

}