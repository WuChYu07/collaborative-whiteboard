/*
 * Swing canvas panel that renders the shared whiteboard, captures the user's drawing input and broadcasts each action to the server.
 *
 */
import javax.swing.JPanel ;
import java.awt.* ;
import java.awt.event.* ;
import java.util.List ;
import java.util.concurrent.CopyOnWriteArrayList ;
import javax.swing.JOptionPane ;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WhiteBoardPanel extends JPanel implements MouseListener, MouseMotionListener {
    
    private List<DrawCommand> shapes = new CopyOnWriteArrayList<>() ;
    private DrawCommand.ShapeType currentTool = DrawCommand.ShapeType.FREEHAND ;
    private Color currentColor = Color.BLACK ;
    private int startX, startY, endX, endY ;
    private boolean isDragging = false ;
    private int dragX, dragY ;
    private IRemoteWhiteBoard server ;
    private String username ;
    private float strokeSize = 2f ;
    private float eraserSize = 20f ;
    private final ExecutorService networkExecutor = Executors.newSingleThreadExecutor() ;

    public WhiteBoardPanel(IRemoteWhiteBoard server, String username) {
        this.server = server ;
        this.username = username ;
        this.setBackground(Color.WHITE) ;
        this.addMouseListener(this) ;
        this.addMouseMotionListener(this) ;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g) ;
        Graphics2D g2d = (Graphics2D) g ;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Draw all shapes from the history
        for (DrawCommand cmd : shapes) { 
            drawShape(g2d, cmd) ; 
        } // for

        // If currently dragging and the tool is not freehand or eraser, draw a preview shape
        if (isDragging && currentTool != DrawCommand.ShapeType.FREEHAND 
            && currentTool != DrawCommand.ShapeType.ERASER) {
            DrawCommand previewCmd = new DrawCommand(currentTool, startX, startY, dragX, dragY, currentColor, strokeSize) ;
            drawShape(g2d, previewCmd) ;
        } // if
    }

    private void drawShape(Graphics2D g2d, DrawCommand cmd) {
        g2d.setColor(cmd.getColor());

        // If the tool is eraser, we want to draw with a thick white stroke to "erase" existing shapes
        if ( cmd.getType() == DrawCommand.ShapeType.ERASER ) {
            g2d.setStroke(new BasicStroke(cmd.getStrokeSize())); 
            g2d.setColor(Color.WHITE);           
        } // if
        else { 
            g2d.setStroke(new BasicStroke(cmd.getStrokeSize())); 
        } // else

        // If the command is text, we need to draw the text instead of shapes
        if ( cmd.getType() == DrawCommand.ShapeType.TEXT ) {
            g2d.setFont(new Font("Arial", Font.BOLD, 16)) ;
            if ( cmd.getText() != null ) {
                g2d.drawString(cmd.getText(), cmd.getStartX(), cmd.getStartY()) ;
            } // if

            return ; 
        } // if

        int minX = Math.min(cmd.getStartX(), cmd.getEndX()) ;
        int minY = Math.min(cmd.getStartY(), cmd.getEndY()) ;
        int width = Math.abs(cmd.getStartX() - cmd.getEndX()) ;
        int height = Math.abs(cmd.getStartY() - cmd.getEndY()) ;

        switch (cmd.getType()) {
            case LINE: 
                g2d.drawLine(cmd.getStartX(), cmd.getStartY(), cmd.getEndX(), cmd.getEndY()) ; 
                break ;

            case FREEHAND: 
                g2d.drawLine(cmd.getStartX(), cmd.getStartY(), cmd.getEndX(), cmd.getEndY()) ; 
                break ;

            case ERASER: 
                g2d.drawLine(cmd.getStartX(), cmd.getStartY(), cmd.getEndX(), cmd.getEndY()) ; 
                break ;

            case RECTANGLE: 
                g2d.drawRect(minX, minY, width, height) ; 
                break ;

            case CIRCLE: 
                g2d.drawOval(minX, minY, width, height) ; 
                break ;

            case TRIANGLE:
                int[] xPoints = {minX + width / 2, minX, minX + width} ;
                int[] yPoints = {minY, minY + height, minY + height} ;

                // If dragging upwards, we need to adjust the yPoints to flip the triangle
                if (cmd.getEndY() < cmd.getStartY()) {
                    // drawing upwards, flip the triangle
                    yPoints[0] = minY + height ; 
                    yPoints[1] = minY ;          
                    yPoints[2] = minY ;         
                } // if
                else {
                    // drawing downwards, normal case
                    yPoints[0] = minY ;          
                    yPoints[1] = minY + height ; 
                    yPoints[2] = minY + height ; 
                } // else

                g2d.drawPolygon(xPoints, yPoints, 3) ;
                break;

            default: break ; 
        } // switch
    }

    private void broadcastToServer(DrawCommand cmd) {
        networkExecutor.submit(() -> {
            try { 
                if (server != null) server.broadcastDrawCMD(cmd) ;  
            }  // try
            catch (Exception ex) { 
                System.out.println("Error broadcasting draw command to server: " + ex.getMessage()) ;
            } // catch
        }) ;
        
    }

    public void addShape(DrawCommand cmd) { 
        // Add a new shape to the canvas and repaint.
        // Used both for the user's own drawing and for commands pushed by the server.
        shapes.add(cmd) ; 
        repaint() ; 
    }

    @Override
    public void mousePressed(MouseEvent e) {
        startX = e.getX() ;
        startY = e.getY() ;

        if ( currentTool == DrawCommand.ShapeType.TEXT ) {
            isDragging = false;
            String inputText = JOptionPane.showInputDialog(this, "Enter your text:", "Text Input", JOptionPane.PLAIN_MESSAGE);
            if ( inputText != null && !inputText.trim().isEmpty() ) {
                DrawCommand cmd = new DrawCommand(currentTool, startX, startY, currentColor, inputText, strokeSize) ;
                addShape(cmd) ; 
                broadcastToServer(cmd) ; 
            } // if
        } // if
        else {
            isDragging = true ; 
            endX = startX ; 
            endY = startY ; 
            // Start the preview at the click point, not where the last drag ended
            dragX = startX ; 
            dragY = startY ; 
        } // else
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        endX = e.getX() ; 
        endY = e.getY() ;

        if (currentTool == DrawCommand.ShapeType.FREEHAND || currentTool == DrawCommand.ShapeType.ERASER) {
            float currentStrokeSize = (currentTool == DrawCommand.ShapeType.ERASER) ? eraserSize : strokeSize ;
            DrawCommand cmd = new DrawCommand(currentTool, startX, startY, endX, endY, currentColor, currentStrokeSize) ;
            // paint on the board
            addShape(cmd) ; 

            // broadcast the command to everyone else through server
            broadcastToServer(cmd) ;
            startX = endX ; 
            startY = endY ;
        } // if
        else {
            dragX = e.getX() ; 
            dragY = e.getY() ; 
            repaint() ;
        } // else
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        isDragging = false ; 
        endX = e.getX() ; 
        endY = e.getY() ;

        // Shapes are sent once, when the drag ends
        if ( currentTool != DrawCommand.ShapeType.FREEHAND 
            && currentTool != DrawCommand.ShapeType.ERASER 
            && currentTool != DrawCommand.ShapeType.TEXT ) {
            DrawCommand cmd = new DrawCommand(currentTool, startX, startY, endX, endY, currentColor, strokeSize) ;
            addShape(cmd) ; 
            broadcastToServer(cmd) ;
        } // if
    }

    @Override 
    public void mouseMoved(MouseEvent e) {}

    @Override 
    public void mouseClicked(MouseEvent e) {}

    @Override 
    public void mouseEntered(MouseEvent e) {}

    @Override 
    public void mouseExited(MouseEvent e) {}

    
    public void clear() { 
        shapes.clear() ; 
        repaint() ; 
    }

    public void loadHistory( List<DrawCommand> history ) {
        if ( history != null && !history.isEmpty() ) { 
            // Put the history in front: commands pushed while we were joining are already in the list
            shapes.addAll(0, history) ; 
            repaint()  ;
        } // if

    }

    public void setCurrentTool( DrawCommand.ShapeType currentTool ) { 
        this.currentTool = currentTool ; 
    }

    public void setCurrentColor( Color currentColor ) { 
        this.currentColor = currentColor ; 
    }

    // The pen and the eraser keep their own size
    public float getCurrentSize() {
        return currentTool == DrawCommand.ShapeType.ERASER ? eraserSize : strokeSize ;
    }

    public void setCurrentSize(float size) {
        if ( currentTool == DrawCommand.ShapeType.ERASER ) eraserSize = size ;
        else strokeSize = size ;
    }
}