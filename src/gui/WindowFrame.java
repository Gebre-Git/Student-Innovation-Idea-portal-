package gui;

import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.geometry.Pos;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import static gui.PortalApp.*;

final class WindowFrame {
    private final Stage stage;
    private double x, y, width, height, mouseX, mouseY;
    private int horizontal, vertical;

    WindowFrame(Stage stage) {
        this.stage=stage;
    }

    Scene create(Region page) {
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setMinWidth(800);
        stage.setMinHeight(540);
        var minimize=control("Minimize",()->stage.setIconified(true));
        var maximize=control("Maximize",this::toggle);
        stage.maximizedProperty().addListener((o,old,value)->describe(maximize,value?"Restore":"Maximize"));
        var close=control("Close",stage::close);

        var handle=space();
        handle.setOnMousePressed(this::remember);
        handle.setOnMouseDragged(e->{
            if(e.isPrimaryButtonDown() && !stage.isMaximized()) {
                stage.setX(x+e.getScreenX()-mouseX);
                stage.setY(y+e.getScreenY()-mouseY);
            }
        });
        handle.setOnMouseClicked(e->{
            if(e.getButton()==MouseButton.PRIMARY && e.getClickCount()==2) toggle();
        });
        var controls=row(8,handle,minimize,maximize,close);
        controls.setMaxHeight(Region.USE_PREF_SIZE);
        controls.setPickOnBounds(false);
        // Keep the compact sidebar's first navigation button clickable.
        StackPane.setMargin(controls,new Insets(10,16,0,80));
        StackPane.setAlignment(controls,Pos.TOP_RIGHT);
        var bounds=Screen.getPrimary().getVisualBounds();
        var scene=new Scene(new StackPane(page,controls),
            Math.min(1440,bounds.getWidth()),Math.min(900,bounds.getHeight()));
        scene.addEventFilter(MouseEvent.MOUSE_MOVED,e->{
            edges(e,scene);
            scene.setCursor(cursor());
        });
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED,e->{
            edges(e,scene);
            if(e.isPrimaryButtonDown() && cursor()!=Cursor.DEFAULT) {
                remember(e);
                e.consume();
            } else horizontal=vertical=0;
        });
        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED,e->{
            if(horizontal==0 && vertical==0) return;
            double w=Math.max(stage.getMinWidth(),width+horizontal*(e.getScreenX()-mouseX));
            double h=Math.max(stage.getMinHeight(),height+vertical*(e.getScreenY()-mouseY));
            if(horizontal<0) stage.setX(x+width-w);
            if(vertical<0) stage.setY(y+height-h);
            if(horizontal!=0) stage.setWidth(w);
            if(vertical!=0) stage.setHeight(h);
            e.consume();
        });
        return scene;
    }

    private void remember(MouseEvent e) {
        x=stage.getX();
        y=stage.getY();
        width=stage.getWidth();
        height=stage.getHeight();
        mouseX=e.getScreenX();
        mouseY=e.getScreenY();
    }

    private void edges(MouseEvent e,Scene scene) {
        horizontal=vertical=0;
        if(stage.isMaximized()) return;
        horizontal=e.getSceneX()<5?-1:e.getSceneX()>scene.getWidth()-5?1:0;
        vertical=e.getSceneY()<5?-1:e.getSceneY()>scene.getHeight()-5?1:0;
    }

    private Cursor cursor() {
        if(vertical<0) return horizontal<0?Cursor.NW_RESIZE:horizontal>0?Cursor.NE_RESIZE:Cursor.N_RESIZE;
        if(vertical>0) return horizontal<0?Cursor.SW_RESIZE:horizontal>0?Cursor.SE_RESIZE:Cursor.S_RESIZE;
        return horizontal<0?Cursor.W_RESIZE:horizontal>0?Cursor.E_RESIZE:Cursor.DEFAULT;
    }

    private void toggle() { stage.setMaximized(!stage.isMaximized()); }

    private Button control(String name,Runnable action) {
        var b=button("","window-control","",action);
        describe(b,name);
        return b;
    }

    private void describe(Button button,String name) {
        button.setGraphic(Art.icon(name,GREEN,18));
        button.setAccessibleText(name);
        button.setTooltip(new Tooltip(name));
    }
}
