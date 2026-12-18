package gui;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import java.nio.file.Files;

/** Exercise the same scene at desktop and compact sizes without a window manager. */
public class WindowCheck {
    static void check(boolean value,String message) {
        if(!value) throw new AssertionError(message);
    }

    static Button control(Stage stage,String name) {
        return stage.getScene().getRoot().lookupAll(".window-control").stream()
            .map(Button.class::cast).filter(b->name.equals(b.getAccessibleText()))
            .findFirst().orElseThrow(()->new AssertionError(name));
    }

    static void resize(Region frame,int width,int height) {
        frame.resize(width,height);
        frame.applyCss();
        frame.layout();
        frame.layout();
    }

    static void run() throws Exception {
        var file=Files.createTempFile("portal-window-", ".db");
        file.toFile().deleteOnExit();
        System.setProperty("portal.database.url","jdbc:sqlite:"+file);
        var app=new PortalApp();
        var stage=new Stage();
        app.start(stage);
        var frame=(Region)stage.getScene().getRoot();
        resize(frame,1440,900);
        var email=(TextField)app.root.lookup(".text-field");
        email.setText("draft@sit.edu");
        resize(frame,800,540);
        check(email.getScene()==stage.getScene() && email.getText().equals("draft@sit.edu"),"Lost draft");
        app.auth(true);
        resize(frame,800,540);
        var create=app.root.lookupAll(".button").stream().filter(Button.class::isInstance)
            .map(Button.class::cast).filter(b->"Create account".equals(b.getText())).findFirst().orElseThrow();
        check(create.localToScene(create.getBoundsInLocal()).getMaxY()<=frame.getHeight(),
            "Registration action falls below the compact window");
        app.user=app.db.student;
        app.go(PortalApp.TEAMS);
        resize(frame,800,540);
        var search=(TextField)app.content.lookup(".text-field");
        check("Search ideas".equals(search.getPromptText()),"Compact search hint");
        search.setText("shuttle");
        resize(frame,1440,900);
        check(search.getPromptText().equals(search.getAccessibleText()),"Full search hint");
        check("shuttle".equals(search.getText()),"Lost search query on resize");
        app.go(PortalApp.DASH);
        for(int width:new int[]{1440,800,1190,1440}) {
            resize(frame,width,800);
            var cards=(GridPane)app.content.getChildren().get(1);
            var second=cards.getChildren().get(1);
            check(GridPane.getRowIndex(second)==(width==1440?0:1),"Dashboard layout at "+width);
            check(cards.getBoundsInParent().getMaxY()<app.content.getChildren().get(2).getBoundsInParent().getMinY(),"Overlapping cards");
        }
        app.user=app.db.helper;
        String longTitle="Solar charging stations for students across the library and engineering buildings";
        app.select(PortalApp.ASSIGNED).get(0).title=longTitle;
        app.go(PortalApp.DASH);
        resize(frame,800,540);
        var heading=app.content.lookupAll(".label").stream().filter(Label.class::isInstance)
            .map(Label.class::cast).filter(l->longTitle.equals(l.getText())).findFirst().orElseThrow();
        check(heading.getHeight()>heading.getFont().getSize()*2,"Long idea title did not wrap");
        check(heading.getBoundsInParent().getMaxY()<=heading.getParent().getLayoutBounds().getMaxY(),
            "Title spills outside the card header");
        control(stage,"Maximize").fire();
        check(stage.isMaximized(),"Maximize");
        control(stage,"Restore").fire();
        check(!stage.isMaximized(),"Restore");
        control(stage,"Minimize").fire();
        check(stage.isIconified(),"Minimize");
        stage.setIconified(false);
        control(stage,"Close").fire();
        check(!stage.isShowing(),"Close");
        System.out.println("Window checks passed");
    }

    public static void main(String[] args) {
        Platform.startup(()->Platform.runLater(()->{
            try { run(); }
            catch(Throwable e) { e.printStackTrace(); System.exit(1); }
            Platform.exit();
        }));
    }
}
