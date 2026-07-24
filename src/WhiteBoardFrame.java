/*
 * Main application window that assembles the whiteboard GUI (canvas, toolbars, color palette, user list, chat area and manager-only file menu).
 *
 * Author: ChengYuan Wu
 * Student ID: 1733129
 */
import javax.swing.* ;
import java.awt.* ;
import java.io.* ;
import java.util.List ;

public class WhiteBoardFrame extends JFrame {
    private WhiteBoardPanel canvas ;
    private DefaultListModel<String> userListModel ;
    private JList<String> userList ;
    private JTextArea chatArea ;
    private JTextField chatInput ;
    private String currentFilePath = null ;

    private final Color[] COLORS = {
        Color.BLACK, Color.DARK_GRAY, 
        Color.GRAY, Color.LIGHT_GRAY, 
        Color.WHITE, Color.RED, 
        Color.PINK, Color.ORANGE,
        Color.YELLOW, Color.GREEN, 
        Color.MAGENTA, Color.CYAN, 
        Color.BLUE, new Color(128, 0, 128), 
        new Color(165, 42, 42), new Color(0, 128, 128)
    } ;

    public WhiteBoardFrame(IRemoteWhiteBoard server, String username, boolean isManager) {
        super( "Distributed Shared White Board - User: " + username + (isManager ? " (Manager)" : "") ) ;
        
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE) ;
        // Catch the window closing event to perform close operations
        this.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                try {
                    if (server != null) {
                        if (isManager) server.terminateBoard() ;
                        else server.removeClient(username) ;
                    } // if
                } // try
                catch (Exception e) { 
                    System.out.println("Error during disconnection: " + e.getMessage()) ; 
                } // catch
                System.exit(0) ;
            }
        }) ;

        setSize(1000, 700); setLayout(new BorderLayout()) ;

        canvas = new WhiteBoardPanel(server, username) ;
        add(canvas, BorderLayout.CENTER) ;

        JToolBar toolBar = new JToolBar("Tools") ; 
        toolBar.setFloatable(false) ;

        DrawCommand.ShapeType[] tools = { 
            DrawCommand.ShapeType.FREEHAND, 
            DrawCommand.ShapeType.LINE, 
            DrawCommand.ShapeType.CIRCLE, 
            DrawCommand.ShapeType.RECTANGLE, 
            DrawCommand.ShapeType.TRIANGLE, 
            DrawCommand.ShapeType.TEXT,
            DrawCommand.ShapeType.ERASER 
        } ;

        String[] toolNames = { 
            "Freehand", 
            "Line", 
            "Circle", 
            "Rectangle", 
            "Triangle", 
            "Text", 
            "Eraser" 
        } ;

        for (int i = 0; i < tools.length; i++) {
            final DrawCommand.ShapeType tool = tools[i] ;
            JButton button = new JButton( toolNames[i] ) ;
            button.addActionListener(e -> canvas.setCurrentTool(tool)) ;
            toolBar.add(button) ;
        } // for

        JSlider sizeSlider = new JSlider(2, 50, 20) ;
        sizeSlider.setPreferredSize(new Dimension(100, 40)) ;
        sizeSlider.setToolTipText("Adjust Stroke/Eraser Size") ;

        sizeSlider.addChangeListener(e -> {
            int size = sizeSlider.getValue() ;

            canvas.setEraserSize((float) size) ;
            canvas.setStrokeSize((float) size ) ; 
        }) ;

        toolBar.addSeparator() ; 
        toolBar.add(new JLabel(" Size: ")) ;
        toolBar.add(sizeSlider) ;
         
        add(toolBar, BorderLayout.NORTH);

        JToolBar colorBar = new JToolBar("Colors") ; 
        colorBar.setFloatable(false) ;

        // Swatch that shows the user's currently selected color (default to BLACK to match WhiteBoardPanel)
        JPanel currentColorIndicator = new JPanel() ;
        currentColorIndicator.setBackground(Color.BLACK) ;
        // Lock to a fixed 20x20 square so the toolbar's BoxLayout cannot stretch it
        Dimension swatchSize = new Dimension(20, 20) ;
        currentColorIndicator.setPreferredSize(swatchSize) ;
        currentColorIndicator.setMinimumSize(swatchSize) ;
        currentColorIndicator.setMaximumSize(swatchSize) ;
        currentColorIndicator.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1)) ;

        for ( Color color : COLORS ) {
            JButton colorButton = new JButton() ; 
            colorButton.setBackground(color) ; 
            colorButton.setOpaque(true) ; 
            colorButton.setBorderPainted(false) ; 
            colorButton.setPreferredSize(new Dimension(40, 40)) ;
            colorButton.addActionListener(e -> {
                canvas.setCurrentColor(color) ;
                currentColorIndicator.setBackground(color) ;
            }) ;
            colorBar.add(colorButton) ;
        } // for

        colorBar.addSeparator() ;
        colorBar.add(new JLabel(" Current: ")) ;
        colorBar.add(currentColorIndicator) ;

        add(colorBar, BorderLayout.SOUTH) ;

        // Right side of UI: User List + Chat
        JPanel rightPanel = new JPanel(new BorderLayout()) ; 
        rightPanel.setPreferredSize(new Dimension(250, 0)) ;

        // User List
        JPanel userPanelList = new JPanel(new BorderLayout()) ;
        userListModel = new DefaultListModel<>() ; 
        userListModel.addElement(username) ; 
        userList = new JList<>(userListModel) ;

        // Add a scroll on user list
        JScrollPane userScrollPane = new JScrollPane(userList); 
        userScrollPane.setBorder(BorderFactory.createTitledBorder("Online Peers")) ;
        userPanelList.add(userScrollPane, BorderLayout.CENTER) ;

        if (isManager) {
            JButton kickButton = new JButton("Kick Selected User");
            kickButton.addActionListener(e -> {
                String selectedUser = userList.getSelectedValue() ;
                if (selectedUser != null && !selectedUser.equals(username)) {
                    try { 
                        server.kickClient(selectedUser) ; 
                    } // try
                    catch (Exception ex) { 
                        ex.printStackTrace() ; 
                    } // catch
                }
            });
            userPanelList.add(kickButton, BorderLayout.SOUTH) ;
        } // if

        rightPanel.add(userPanelList, BorderLayout.NORTH) ;

        // Chat Area
        JPanel chatPanel = new JPanel(new BorderLayout()) ;
        chatArea = new JTextArea() ; 
        chatArea.setEditable(false) ; 
        chatArea.setLineWrap(true) ;

        // Add a scroll on chat area
        JScrollPane chatScrollPane = new JScrollPane(chatArea) ; 
        chatScrollPane.setBorder(BorderFactory.createTitledBorder("Chat Area")) ;
        chatPanel.add(chatScrollPane, BorderLayout.CENTER) ;

        chatInput = new JTextField() ;
        chatInput.addActionListener(e -> {
            String text = chatInput.getText() ;
            // if the message is not empty, send it to server and clear the input field
            if ( !text.trim().isEmpty() ) {
                new Thread(() -> {
                    // send message to server to broadcast
                    try { 
                        server.broadcastChatMessage(username, text) ;   
                        SwingUtilities.invokeLater(() -> chatInput.setText("")) ; 
                    } // try
                    catch (Exception ex) { 
                        System.out.println("Error sending chat message: " + ex.getMessage()) ; 
                    } // catch
                }).start() ;
                
            } // if
        }) ;

        chatPanel.add(chatInput, BorderLayout.SOUTH) ;
        rightPanel.add(chatPanel, BorderLayout.CENTER) ;

        add(rightPanel, BorderLayout.EAST) ;

        createMenuBar(server, isManager) ;
        setLocationRelativeTo(null); setVisible(true) ;
    }

    public WhiteBoardPanel getCanvas() { 
        return canvas ; 
    }

    public void updateUserListUI(String[] users) { 
        userListModel.clear() ; 
        for (String u : users) {
            userListModel.addElement(u) ; 
        } // for
    }

    public void addChatMessage(String username, String message) { 
        chatArea.append("[" + username + "]: " + message + "\n") ; 
        chatArea.setCaretPosition(chatArea.getDocument().getLength()) ; 
    }

    private void createMenuBar(IRemoteWhiteBoard server, boolean isManager) {
        // Only Manager has access to File menu
        if ( !isManager ) return ; 

        // Create File menu with options: New, Open, Save, Save As, Close
        JMenuBar menuBar = new JMenuBar() ; 
        JMenu fileMenu = new JMenu("File") ;

        // New Whiteboard: Clear current board and notify all clients
        JMenuItem newItem = new JMenuItem("New") ;
        newItem.addActionListener(e -> { 
            new Thread(() -> {
                try { 
                    server.newWhiteBoard() ; 
                }  // try
                catch (Exception ex) { 
                    System.out.println("Error creating new whiteboard: " + ex.getMessage()) ;
                } // catch
            }).start() ;
            
        }) ;

        // Open Whiteboard: Load a saved whiteboard file and broadcast to all clients
        JMenuItem openItem = new JMenuItem("Open") ;
        openItem.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser() ;
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                new Thread(() -> {
                    try ( ObjectInputStream in = new ObjectInputStream(new FileInputStream(chooser.getSelectedFile()))) {
                        List<DrawCommand> history = (List<DrawCommand>) in.readObject() ;
                        server.loadWhiteBoard(history) ; 
                        currentFilePath = chooser.getSelectedFile().getAbsolutePath() ;
                    } // try
                    catch ( Exception ex ) { 
                        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Error opening file.")) ;
                    } // catch
                }).start() ;
                
            } // if
        }) ;

        JMenuItem saveItem = new JMenuItem("Save") ; 
        saveItem.addActionListener(e -> saveFile(server, false)) ;

        JMenuItem saveAsItem = new JMenuItem("Save As") ; 
        saveAsItem.addActionListener(e -> saveFile(server, true)) ; 
        
        JMenuItem closeItem = new JMenuItem("Close") ; 
        closeItem.addActionListener(e -> dispatchEvent(new java.awt.event.WindowEvent(this, java.awt.event.WindowEvent.WINDOW_CLOSING))) ;

        menuBar.add(newItem) ;
        menuBar.add(openItem) ; 
        menuBar.add(saveItem) ; 
        menuBar.add(saveAsItem) ; 
        menuBar.add(closeItem) ; 
        setJMenuBar(menuBar) ;
    }

    private void saveFile(IRemoteWhiteBoard server, boolean isSaveAs) {
        if ( isSaveAs || currentFilePath == null ) {
            // opeen a file chooser dialog to select save location
            JFileChooser chooser = new JFileChooser() ;
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) { 
                currentFilePath = chooser.getSelectedFile().getAbsolutePath() ; 
            } // if
            else return ;
        } // if

        new Thread(() -> {
            // Not saveAS, but currentFilePath is null, meaning user has never saved before, we also need to open file chooser
            try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(currentFilePath))) {
                out.writeObject(server.getBoardState()) ; 
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "File saved successfully!")) ;
            } // try
            catch (Exception ex) { 
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Error saving file.")) ;
            } // catch
        }).start() ;
        
    }
}