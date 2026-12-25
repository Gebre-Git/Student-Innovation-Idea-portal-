package gui;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import java.nio.file.Files;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import dao.CategoryDAO;
import dao.IdeaDAO;
import dao.UserDAO;

/** Exercise the same scene at desktop and compact sizes without a window manager. */
public class WindowCheck {
    private static final CountDownLatch COMPLETED=new CountDownLatch(1);
    private static final AtomicReference<Throwable> FAILURE=new AtomicReference<>();
    private static int studentId;
    private static int helperId;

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
        var student=new model.User(app.db.student.name,app.db.student.email,
                "window-check-password-hash",model.Role.STUDENT);
        check(new UserDAO().saveUser(student),"Could not seed window-check student");
        studentId=new UserDAO().findByEmail(student.getEmail()).orElseThrow().getUserId();
        var helper=new model.User(app.db.helper.name,app.db.helper.email,
                "window-check-helper-hash",model.Role.HELPER);
        check(new UserDAO().saveUser(helper),"Could not seed window-check helper");
        helperId=new UserDAO().findByEmail(helper.getEmail()).orElseThrow().getUserId();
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
        app.currentUserId=studentId;
        app.go(PortalApp.TEAMS);
        var profileIdentity=app.root.lookup(".profile-identity");
        check(profileIdentity instanceof Button,"Profile identity should be one clickable target");
        ((Button)profileIdentity).fire();
        check(PortalApp.PROFILE.equals(app.page),"Profile identity should open My Profile");
        app.go(PortalApp.TEAMS);
        Platform.runLater(()->{
            try {
                checkTeamsAndWindow(app,stage,frame);
            } catch(Throwable e) {
                FAILURE.set(e);
            } finally {
                COMPLETED.countDown();
                Platform.exit();
            }
        });
    }

    static void checkTeamsAndWindow(PortalApp app,Stage stage,Region frame) throws Exception {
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
        String longTitle="Solar charging stations for students across the library and engineering buildings";
        int categoryId=new CategoryDAO().findByName("Education").orElseThrow().getCategoryId();
        int ideaId=new IdeaDAO().saveIdeaAndReturnId(
                new model.Idea(longTitle,"Window check idea",categoryId,studentId))
                .orElseThrow();
        check(new IdeaDAO().updateHelperId(ideaId,helperId),"Could not assign window-check helper");
        app.user=app.db.helper;
        app.currentUserId=helperId;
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
            try {
                run();
            } catch(Throwable e) {
                FAILURE.set(e);
                COMPLETED.countDown();
                Platform.exit();
            }
        }));
        try {
            if(!COMPLETED.await(30,TimeUnit.SECONDS)) {
                throw new AssertionError("Window checks did not complete.");
            }
        } catch(InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted while waiting for window checks.",e);
        }
        if(FAILURE.get()!=null) {
            throw new AssertionError("Window checks failed.",FAILURE.get());
        }
    }
}
