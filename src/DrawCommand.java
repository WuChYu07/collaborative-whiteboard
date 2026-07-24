/*
 * Serializable data object that represents a single drawing or text action exchanged between the server and clients.
 *
 * Author: ChengYuan Wu
 * Student ID: 1733129
 */
import java.io.Serializable;
import java.awt.Color;

public class DrawCommand implements Serializable {
    private static final long serialVersionUID = 1L ;
    private float strokeSize ;

    // 定義畫筆動作或圖形類型
    public enum ShapeType {
        LINE, CIRCLE, RECTANGLE, TRIANGLE, FREEHAND, TEXT, ERASER
    }

    private ShapeType type ;
    private int startX, startY, endX, endY ;
    private Color color ;
    private String text ;

    public DrawCommand( ShapeType type, int startX, int startY, int endX, int endY, Color color, float strokeSize ) {
        this.type = type ;
        this.startX = startX ;
        this.startY = startY ;
        this.endX = endX ;
        this.endY = endY ;
        this.color = color ;
        this.strokeSize = strokeSize ;
    }
    
    public DrawCommand( ShapeType type, int startX, int startY, Color color, String text, float strokeSize ) {
        this.type = type ;
        this.startX = startX ;
        this.startY = startY ;
        this.color = color ;
        this.text = text ;
        this.strokeSize = strokeSize ;
    }

    public void setText( String text ) { 
        this.text = text ; 
    }
    public String getText() { 
        return text ; 
    }
    
    public ShapeType getType() {
         return type ; 
    }
    public void setType( ShapeType type ) { 
        this.type = type ; 
    }
    
    public void setStartX( int startX ) { 
        this.startX = startX ; 
    }
    public int getStartX() { 
        return startX ; 
    }

    public void setStartY( int startY ) { 
        this.startY = startY ; 
    }
    public int getStartY() { 
        return startY ; 
    }

    public void setEndX( int endX ) { 
        this.endX = endX ; 
    }
    public int getEndX() { 
        return endX ; 
    }

    public void setEndY( int endY ) { 
        this.endY = endY ; 
    }
    public int getEndY() { 
        return endY ; 
    }

    public void setColor( Color color ) { 
        this.color = color ; 
    }
    public Color getColor() { 
        return color ; 
    }

    public void setStrokeSize(float strokeSize) {
        this.strokeSize = strokeSize;
    }

    public float getStrokeSize() {
        return strokeSize;
    }

}