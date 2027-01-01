package gui;

import dao.CategoryDAO;
import dao.CommentDAO;
import dao.IdeaDAO;
import dao.IdeaMemberDAO;
import dao.StatusHistoryDAO;
import dao.UserDAO;
import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.*;
import javax.imageio.ImageIO;
import database.DatabaseConnection;
import model.TeamMember;
import security.PasswordHasher;
import static gui.PortalApp.*;
import static gui.Workspace.Status.*;

/** Run on a JavaFX display with test/ and src/ on the class path. Writes the design review set. */
public class PrototypeCheck {
    static PortalApp app;
    static Workspace.Idea submitted;
    static int submittedId;
    static String rejectedTitle;
    static Path databaseFile;
    static final String TEST_PASSWORD="portal-test";
    static void check(boolean value) {
        if (!value) throw new AssertionError();
    }
    static <T> List<T> find(Class<T> type) {
        app.root.applyCss();
        app.root.layout();
        return app.root.lookupAll("*").stream().filter(type::isInstance).map(type::cast)
            .filter(n->((Node)n).isVisible()&&!((Node)n).isDisabled()).toList();
    }
    static Button btn(String text) {
        return find(Button.class).stream().filter(b->text.equals(b.getText())).findFirst().orElseThrow(()->new AssertionError(text));
    }
    static void fire(String name) { btn(name).fire(); }
    static HBox userRow(String email) {
        for(Node node:app.content.getChildren()) if(node instanceof VBox panel) {
            for(Node child:panel.getChildren()) if(child instanceof HBox row
                    && row.getChildren().stream().anyMatch(item->item instanceof javafx.scene.control.Label label
                            && email.equals(label.getText()))) return row;
        }
        throw new AssertionError("No user row for "+email);
    }
    @SuppressWarnings("unchecked")
    static ComboBox<model.Role> roleBox(HBox row) {
        return (ComboBox<model.Role>)row.getChildren().stream()
                .filter(ComboBox.class::isInstance).findFirst().orElseThrow();
    }
    static Button rowButton(HBox row,String text) {
        return (Button)row.getChildren().stream()
                .filter(Button.class::isInstance)
                .map(Button.class::cast)
                .filter(button->text.equals(button.getText()))
                .findFirst().orElseThrow();
    }
    static void login(Workspace.Person person) {
        find(TextField.class).get(0).setText(person.email);
        find(PasswordField.class).get(0).setText(TEST_PASSWORD);
        fire("Sign in");
        check(app.user==person);
    }
    static void seedAccounts() {
        String sql="""
            INSERT INTO users (full_name,email,password_hash,role) VALUES (?,?,?,?)
            ON CONFLICT(email) DO UPDATE SET
                full_name=excluded.full_name,
                password_hash=excluded.password_hash,
                role=excluded.role
            """;
        try(Connection connection=DatabaseConnection.connect();
            PreparedStatement statement=connection.prepareStatement(sql)) {
            for(Workspace.Person person:app.db.people) {
                statement.setString(1,person.name);
                statement.setString(2,person.email);
                statement.setString(3,PasswordHasher.hash(TEST_PASSWORD.toCharArray()));
                statement.setString(4,person.role.name());
                statement.executeUpdate();
            }
        } catch(Exception e) {
            throw new RuntimeException("Unable to seed prototype accounts",e);
        }
    }
    static void seedIdeas() {
        CategoryDAO categories=new CategoryDAO();
        IdeaDAO ideas=new IdeaDAO();
        CommentDAO comments=new CommentDAO();
        dao.ReviewDAO reviews=new dao.ReviewDAO();
        UserDAO users=new UserDAO();
        try {
            for(Workspace.Idea preview:app.db.ideas) {
                int authorId=users.findByEmail(preview.author.email).orElseThrow().getUserId();
                int categoryId=categories.findByName(preview.category).orElseThrow().getCategoryId();
                Integer helperId=preview.helper==null
                        ? null
                        : users.findByEmail(preview.helper.email).orElseThrow().getUserId();
                var createdAt=preview.history.get(0).time();
                var updatedAt=preview.history.get(preview.history.size()-1).time();
                var idea=new model.Idea(0,preview.title,preview.description,categoryId,authorId,
                        helperId,null,model.Idea.STATUS_SUBMITTED,createdAt,updatedAt);
                int ideaId=ideas.saveIdeaAndReturnId(idea)
                        .orElseThrow(()->new IllegalStateException("Unable to seed idea: "+preview.title));
                IdeaMemberDAO members=new IdeaMemberDAO();
                for(Workspace.Person member:preview.team) {
                    int memberId=users.findByEmail(member.email).orElseThrow().getUserId();
                    if(!members.saveMember(new TeamMember(ideaId,memberId,"CONTRIBUTOR"))) {
                        throw new IllegalStateException("Unable to seed team member for idea: "+preview.title);
                    }
                }
                model.IdeaStatus previous=model.IdeaStatus.SUBMITTED;
                for(Workspace.Event event:preview.history.subList(1,preview.history.size())) {
                    String[] transition=event.text().split(" → ",2);
                    if(transition.length!=2) {
                        throw new IllegalStateException("Invalid fixture status history: "+event.text());
                    }
                    model.IdeaStatus next=ideaStatus(transition[1]);
                    int actorId=users.findByEmail(event.actor().email).orElseThrow().getUserId();
                    String feedback=preview.feedback.stream()
                            .filter(comment->comment.time().equals(event.time()))
                            .map(Workspace.Event::text)
                            .findFirst()
                            .orElse("");
                    if(!reviews.recordStatusChange(ideaId,previous,next,actorId,feedback)) {
                        throw new IllegalStateException("Unable to seed status history for idea: "+preview.title);
                    }
                    previous=next;
                }
            }
        } catch(Exception e) {
            throw new RuntimeException("Unable to seed prototype ideas",e);
        }
    }
    static model.IdeaStatus ideaStatus(String label) {
        return Arrays.stream(Workspace.Status.values())
                .filter(status->status.toString().equals(label))
                .map(status->model.IdeaStatus.valueOf(status.name()))
                .findFirst()
                .orElseThrow(()->new IllegalArgumentException("Unknown status: "+label));
    }
    static void checkCategoryManagement() {
        app.go(CATS);
        TextField add=find(TextField.class).stream()
                .filter(field->"New category name".equals(field.getPromptText()))
                .findFirst().orElseThrow();
        add.setText("Portal QA Category");
        fire("Add category");
        try {
            CategoryDAO categories=new CategoryDAO();
            check(categories.findByName("Portal QA Category").isPresent());
            app.go(CATS);
            TextField existing=find(TextField.class).stream()
                    .filter(field->"Portal QA Category".equals(field.getText()))
                    .findFirst().orElseThrow();
            existing.setText("Portal QA Category Updated");
            HBox row=(HBox)existing.getParent();
            rowButton(row,"Save").fire();
            check(categories.findByName("Portal QA Category").isEmpty());
            check(categories.findByName("Portal QA Category Updated").isPresent());
        } catch(Exception e) {
            throw new RuntimeException("Unable to verify category management persistence",e);
        }
    }
    static void checkUserRolePersistence() {
        Workspace.Person tigist=app.db.people.stream()
                .filter(person->person.name.equals("Tigist Girma"))
                .findFirst().orElseThrow();
        HBox row=userRow(tigist.email);
        roleBox(row).getSelectionModel().select(model.Role.STUDENT);
        rowButton(row,"Save role").fire();
        fire("Change role");
        try {
            check(new UserDAO().findByEmail(tigist.email).orElseThrow().getRole()==model.Role.STUDENT);
        } catch(Exception e) {
            throw new RuntimeException("Unable to verify saved user role",e);
        }
        fire("Sign out");
        login(tigist);
        check(app.user.role==model.Role.STUDENT);
        fire("Sign out");
        login(app.db.admin);
        app.go(USERS);
        row=userRow(tigist.email);
        roleBox(row).getSelectionModel().select(model.Role.HELPER);
        rowButton(row,"Save role").fire();
        fire("Change role");
        try {
            check(new UserDAO().findByEmail(tigist.email).orElseThrow().getRole()==model.Role.HELPER);
        } catch(Exception e) {
            throw new RuntimeException("Unable to restore the fixture helper role",e);
        }
    }
    static void restartPersistenceCheck() {
        app.stage.close();
        app=new PortalApp();
        app.start(new Stage());

        login(app.db.student);
        app.go(MY);
        Workspace.Idea reviewed=app.db.ideas.stream()
                .filter(idea->idea.title.equals("Accessible Campus Map"))
                .findFirst().orElseThrow();
        check(reviewed.status==APPROVED);
        check(reviewed.history.size()==3);
        check(reviewed.feedback.size()==1
                && reviewed.feedback.get(0).text().contains("accessible entrances"));
        Workspace.Idea helperManaged=app.db.ideas.stream()
                .filter(idea->idea.title.equals("Accessible Campus Map"))
                .findFirst().orElseThrow();
        check(helperManaged.team.stream().anyMatch(member->member.email.equals(app.db.abel.email)));
        app.go(TEAMS);
        Workspace.Idea joined=app.db.ideas.stream()
                .filter(idea->idea.title.equals("Peer Tutoring Network"))
                .findFirst().orElseThrow();
        check(joined.team.contains(app.user));

        fire("Sign out");
        Workspace.Person helper=app.db.helper;
        login(helper);
        app.go(ASSIGNED);
        check(app.db.ideas.stream().anyMatch(idea->idea.title.equals("Accessible Campus Map")
                && idea.helper==app.user));

        fire("Sign out");
        Workspace.Person tigist=app.db.people.stream()
                .filter(person->person.name.equals("Tigist Girma"))
                .findFirst().orElseThrow();
        login(tigist);
        check(app.user.role==model.Role.HELPER);

        fire("Sign out");
        login(app.db.admin);
        app.go(ALL);
        Workspace.Idea rejected=app.db.ideas.stream()
                .filter(idea->idea.title.equals(rejectedTitle))
                .findFirst().orElseThrow();
        check(rejected.status==REJECTED);
        check(rejected.feedback.get(0).text().contains("revised pilot timeline"));
        try {
            check(new CategoryDAO().findByName("Portal QA Category Updated").isPresent());
            check(new UserDAO().findByEmail(tigist.email).orElseThrow().getRole()==model.Role.HELPER);
        } catch(Exception e) {
            throw new RuntimeException("Unable to verify category and role persistence after restart",e);
        }
    }
    static void snap(String name) {
        if(Boolean.getBoolean("portal.skipScreenshots")) return;
        // Allow width-dependent layouts to reflow before capturing the screen.
        app.stage.getScene().getRoot().applyCss();
        app.stage.getScene().getRoot().layout();
        WritableImage img=app.stage.getScene().snapshot(null);
        int w=(int)img.getWidth(), h=(int)img.getHeight();
        check(w==1440 && h==900);
        BufferedImage out=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) out.setRGB(x,y,img.getPixelReader().getArgb(x,y));
        try { ImageIO.write(out,"png",new File("design/screens/"+name+".png")); }
        catch(IOException e) { throw new UncheckedIOException(e); }
    }
    static void guide() {
        var palette=row(16);
        for(String color:List.of("#103737", GREEN,INK,MUTED,"#e1f5ee","#f5f7f8",RED))
            palette.getChildren().add(grow(panel(tile(new Region(),color,60,10),small(color))));
        var buttons=row(16,button(SUBMIT,"primary","plus",()->{}),button("Cancel","","",()->{}),
            link("View all",()->{}),button("Reject","danger","",()->{}));
        var roles=row(18,avatar(app.db.student,40),avatar(app.db.helper,40),avatar(app.db.admin,40));
        var guide=col(24,label("SIT   /   Student Innovation Idea Portal",15,GREEN,true),
            label("Desktop component guide",30,INK,true),palette,
            row(22,grow(panel(title("Typography"),label("Page title   ·   24 bold",24,INK,true),
                title("Section title   ·   19 bold"),body("Body text   ·   15 regular"),small("Metadata   ·   13 regular"))),
                grow(panel(title("Status and identity"),row(14,badge(SUBMITTED),badge(UNDER_REVIEW),badge(APPROVED),badge(REJECTED)),
                    roles,small("Use text with color for every status. Show initials alongside names.")))),
            panel(title("Actions and fields"),buttons,
                row(20,grow(field("Title",input("Give your idea a clear title"))),grow(field("Category",combo(app.db.categories,"Education")))),
                label("Enter a title of up to 200 characters.",13,RED,true)),
            body("Use 36 px horizontal page margins, 22 px between cards and 14 px card corners. Reserve red for errors and rejection."));
        guide.setPadding(new javafx.geometry.Insets(40,80,40,80));
        app.root.getChildren().setAll(guide);
        snap("style-guide");
    }
    static void start() {
        try {
            databaseFile=Files.createTempFile("student-portal-check-",".db");
            Files.deleteIfExists(databaseFile);
            databaseFile.toFile().deleteOnExit();
            System.setProperty("portal.database.url","jdbc:sqlite:"+databaseFile);
        } catch(IOException e) {
            throw new UncheckedIOException(e);
        }
        app=new PortalApp();
        app.start(new Stage());
        seedAccounts();
        seedIdeas();
        checkIdeaMemberDAO();
        checkTeamRosterOrdering();
        snap("sign-in");
        fire("Sign in");
        snap("validation");
        fire("Create an account");
        snap("registration");
        fire("Sign in");
        login(app.db.student);
        snap("student-dashboard");
        fire(BROWSE);
        snap("loading");
        later(PrototypeCheck::browse);
    }
    static void checkIdeaMemberDAO() {
        try {
            var ideas=new IdeaDAO().findAll();
            int ideaId=ideas.get(0).getIdeaId();
            int userId=new UserDAO().findByEmail(app.db.helper.email).orElseThrow().getUserId();
            var members=new IdeaMemberDAO();
            check(members.saveMember(new TeamMember(ideaId,userId,"CONTRIBUTOR")));
            check(members.findByIdeaId(ideaId).stream()
                    .anyMatch(member->member.getUserId()==userId && member.hasRole()));
            check(members.findByUserId(userId).stream()
                    .anyMatch(member->member.getIdeaId()==ideaId));
            check(members.removeMember(ideaId,userId));
            check(members.findByIdeaId(ideaId).stream()
                    .noneMatch(member->member.getUserId()==userId));
        } catch(Exception e) {
            throw new RuntimeException("Unable to verify team membership persistence",e);
        }
    }
    static void checkTeamRosterOrdering() {
        Workspace.Idea idea=app.db.ideas.stream()
                .filter(candidate->candidate.team.size()>1)
                .findFirst().orElseThrow();
        List<String> expected=idea.team.stream()
                .map(person->person.name)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        check(app.members(idea).equals(String.join(", ",expected)));
    }
    static void browse() {
        snap("browse");
        var search=find(TextField.class).get(0);
        search.setText("no matches here");
        snap("empty");
        search.setText("tutoring");
        find(ComboBox.class).get(0).getSelectionModel().select("Education");
        find(ComboBox.class).get(1).getSelectionModel().select(1);
        fire("Request to join");
        snap("join");
        fire("Cancel");
        check(!app.db.ideas.get(0).team.contains(app.user));
        fire("Request to join");
        fire("Request to join");
        check(!app.db.ideas.get(0).team.contains(app.user));
        Workspace.Idea requestedIdea=app.db.ideas.stream()
                .filter(idea->idea.title.equals("Peer Tutoring Network"))
                .findFirst().orElseThrow();
        int requesterId=app.currentUserId;
        try {
            int ideaId=new IdeaDAO().findAll().stream()
                    .filter(idea->idea.getTitle().equals("Peer Tutoring Network"))
                    .findFirst().orElseThrow().getIdeaId();
            check(new IdeaMemberDAO().findByIdeaId(ideaId).stream()
                    .noneMatch(member->member.getUserId()==requesterId));
            dao.TeamJoinRequestDAO requests=new dao.TeamJoinRequestDAO();
            check(requests.findStatus(ideaId,requesterId)
                    .orElseThrow()==model.TeamJoinRequest.Status.PENDING);
            int otherStudentId=new UserDAO().findByEmail(app.db.abel.email)
                    .orElseThrow().getUserId();
            check(!requests.approve(ideaId,requesterId,otherStudentId));
            check(requests.findStatus(ideaId,requesterId)
                    .orElseThrow()==model.TeamJoinRequest.Status.PENDING);
        } catch(Exception e) {
            throw new RuntimeException("Unable to verify the pending team request",e);
        }
        fire("Sign out");
        login(requestedIdea.author);
        app.detail(requestedIdea);
        fire("Approve request");
        try {
            int ideaId=new IdeaDAO().findAll().stream()
                    .filter(idea->idea.getTitle().equals("Peer Tutoring Network"))
                    .findFirst().orElseThrow().getIdeaId();
            check(new IdeaMemberDAO().findByIdeaId(ideaId).stream()
                    .anyMatch(member->member.getUserId()==requesterId));
            check(new dao.TeamJoinRequestDAO().findStatus(ideaId,requesterId)
                    .orElseThrow()==model.TeamJoinRequest.Status.APPROVED);
        } catch(Exception e) {
            throw new RuntimeException("The idea creator could not approve the team request",e);
        }
        fire("Sign out");
        login(app.db.student);
        app.go(TEAMS);
        check(app.db.ideas.stream().anyMatch(idea->idea.title.equals("Peer Tutoring Network")
                && idea.team.contains(app.user)));
        later(()->{
            snap("my-teams");
            check(find(Button.class).stream().noneMatch(b->"Request to join".equals(b.getText())));
            fire(MY);
            later(PrototypeCheck::submit);
        });
    }
    static void submit() {
        snap("my-ideas");
        fire(SUBMIT);
        snap("submit");
        find(TextField.class).get(0).setText("Accessible Campus Map");
        find(TextArea.class).get(0).setText("Map step-free routes between lecture halls and identify entrances with ramps.");
        find(ComboBox.class).get(0).getSelectionModel().selectLast();
        find(TextField.class).get(1).setText("Accessibility");
        snap("other");
        fire("Submit Idea");
        submitted=app.db.ideas.get(0);
        check(submitted.author==app.user && submitted.team.contains(app.user) && submitted.status==SUBMITTED);
        try {
            submittedId=new IdeaDAO().findBySubmitterId(app.currentUserId).stream()
                    .filter(idea->idea.getTitle().equals("Accessible Campus Map"))
                    .findFirst().orElseThrow().getIdeaId();
        } catch(Exception e) {
            throw new RuntimeException("Unable to verify persisted idea",e);
        }
        snap("submitted");
        fire("Back to My Ideas");
        later(()->{
            fire("View idea");
            check(find(Label.class).stream().anyMatch(l->submitted.title.equals(l.getText())));
            fire("Sign out");
            login(app.db.admin);
            snap("admin-dashboard");
            fire(CATS);
            snap("categories");
            checkCategoryManagement();
            fire(USERS);
            snap("users");
            checkUserRolePersistence();
            fire(QUEUE);
            later(PrototypeCheck::review);
        });
    }
    static void review() {
        snap("queue");
        List<model.Idea> expectedQueue;
        try {
            expectedQueue=new ArrayList<>(new IdeaDAO().findAll().stream()
                    .filter(idea->idea.getStatus().equals(model.Idea.STATUS_SUBMITTED)
                            || idea.getStatus().equals(model.Idea.STATUS_UNDER_REVIEW))
                    .toList());
        } catch(Exception e) {
            throw new RuntimeException("Unable to verify review queue ordering",e);
        }
        Collections.reverse(expectedQueue);
        VBox results=(VBox)app.content.getChildren().get(1);
        var displayedTitles=new ArrayList<String>();
        for(int index=1;index<results.getChildren().size();index++) {
            VBox card=(VBox)results.getChildren().get(index);
            HBox heading=(HBox)card.getChildren().get(0);
            displayedTitles.add(((Label)heading.getChildren().get(1)).getText());
        }
        check(displayedTitles.equals(expectedQueue.stream().map(model.Idea::getTitle).toList()));
        // The queue is oldest-first, so filter for this test's newly submitted idea.
        find(TextField.class).get(0).setText(submitted.title);
        fire("Review idea");
        var helpers=find(ComboBox.class).get(0);
        check(helpers.getItems().size()==2);
        helpers.getSelectionModel().selectFirst();
        fire("Assign");
        check(submitted.helper==app.db.helper);
        try {
            int helperId=new UserDAO().findByEmail(app.db.helper.email).orElseThrow().getUserId();
            check(new IdeaDAO().findById(submittedId).orElseThrow().getHelperId()==helperId);
        } catch(Exception e) {
            throw new RuntimeException("Unable to verify persisted helper assignment",e);
        }
        fire("Start review");
        fire("Start review");
        check(submitted.status==UNDER_REVIEW);
        app.detail(submitted);
        fire("Reject");
        check(submitted.status==UNDER_REVIEW);
        snap("rejection-validation");
        find(TextArea.class).get(0).setText("Please include accessible entrances for the science block in the pilot.");
        fire("Approve");
        snap("approval");
        fire("Approve");
        check(submitted.status==APPROVED && submitted.history.size()==3 && submitted.feedback.size()==1);
        try {
            var stored=new IdeaDAO().findById(submittedId).orElseThrow();
            var history=new StatusHistoryDAO().findByIdeaId(submittedId);
            var comments=new CommentDAO().getCommentsForIdea(submittedId);
            check(stored.getStatus().equals("APPROVED"));
            check(stored.getReviewedByAdminId()==app.currentUserId);
            check(history.size()==3);
            check(history.get(1).getNewStatus()==model.IdeaStatus.UNDER_REVIEW);
            check(history.get(2).getNewStatus()==model.IdeaStatus.APPROVED);
            check(comments.size()==1 && comments.get(0).getCommentText().contains("accessible entrances"));
        } catch(Exception e) {
            throw new RuntimeException("Unable to verify persisted review decision",e);
        }
        check(!submitted.canReadFeedback(app.db.abel));
        check(find(Button.class).stream().noneMatch(b->"Approve".equals(b.getText())));
        app.detail(app.db.ideas.get(2));
        snap("review");
        fire("Sign out");
        login(app.db.helper);
        snap("helper-dashboard");
        check(find(Button.class).stream().anyMatch(b->"View idea".equals(b.getText())));
        fire("View idea");
        fire("Add student");
        ComboBox<?> studentPicker=find(ComboBox.class).get(0);
        int abelIndex=-1;
        for(int index=0;index<studentPicker.getItems().size();index++) {
            Object option=studentPicker.getItems().get(index);
            if(option instanceof Workspace.Person person
                    && person.email.equals(app.db.abel.email)) {
                abelIndex=index;
                break;
            }
        }
        check(abelIndex>=0);
        studentPicker.getSelectionModel().select(abelIndex);
        fire("Add to team");
        check(submitted.team.stream().anyMatch(member->member.email.equals(app.db.abel.email)));
        try {
            int abelId=new UserDAO().findByEmail(app.db.abel.email).orElseThrow().getUserId();
            check(new IdeaMemberDAO().findByIdeaId(submittedId).stream()
                    .anyMatch(member->member.getUserId()==abelId));
        } catch(Exception e) {
            throw new RuntimeException("Unable to verify helper-added team member",e);
        }
        check(find(TextArea.class).stream().anyMatch(area->
                area.getPromptText().startsWith("Write an update or question")));
        String helperUpdate="I can help review the prototype this week.";
        find(TextArea.class).stream()
                .filter(area->area.getPromptText().startsWith("Write an update or question"))
                .findFirst().orElseThrow().setText(helperUpdate);
        fire("Post update");
        try {
            check(new dao.TeamDiscussionDAO().findByIdeaId(submittedId).stream()
                    .anyMatch(message->message.getAuthorRole()==model.Role.HELPER
                            && message.getMessage().equals(helperUpdate)));
        } catch(Exception e) {
            throw new RuntimeException("Unable to verify saved helper discussion update",e);
        }
        check(find(Label.class).stream().anyMatch(l->submitted.feedback.get(0).text().equals(l.getText())));
        snap("helper-details");
        fire("Sign out");
        login(app.db.student);
        app.go(MY);
        app.detail(submitted);
        check(submitted.history.size()==3 && submitted.feedback.size()==1);
        check(find(Label.class).stream().anyMatch(label->helperUpdate.equals(label.getText())));
        snap("details");
        fire("Sign out");
        login(app.db.admin);
        var rejected=app.db.ideas.get(2);
        rejectedTitle=rejected.title;
        app.detail(rejected);
        find(TextArea.class).get(0).setText("The proposal needs a sensor budget before we can fund a pilot.");
        fire("Reject");
        snap("reject");
        fire("Reject");
        check(rejected.status==REJECTED && rejected.feedback.get(0).text().contains("sensor budget"));
        check(find(Button.class).stream().noneMatch(b->"Reject".equals(b.getText())));
        String followUp="Please add the revised pilot timeline before resubmission.";
        app.detail(rejected);
        find(TextArea.class).get(0).setText(followUp);
        fire("Post comment");
        check(rejected.feedback.get(0).text().equals(followUp));
        Integer rejectedId=app.persistedIdeaIds.get(rejected);
        try {
            check(rejectedId!=null);
            check(new CommentDAO().getCommentsForIdea(rejectedId).stream()
                    .anyMatch(comment->comment.getCommentText().equals(followUp)));
        } catch(Exception e) {
            throw new RuntimeException("Unable to verify persisted admin comment",e);
        }
        app.go(ALL);
        check(rejected.feedback.get(0).text().equals(followUp));
        fire("Sign out");
        fire("Create an account");
        var fields=find(TextField.class);
        fields.get(0).setText("Test Student");
        fields.get(1).setText("test@sit.edu");
        fields.get(2).setText("sample-password");
        fields.get(3).setText("sample-password");
        fire("Create account");
        check(app.user.role==model.Role.STUDENT);
        final model.User stored;
        try {
            stored=new UserDAO().findByEmail("test@sit.edu").orElseThrow();
        } catch(Exception e) {
            throw new RuntimeException("Unable to read the registered test user",e);
        }
        check(!stored.getPasswordHash().equals("sample-password"));
        fire("Sign out");
        find(TextField.class).get(0).setText("test@sit.edu");
        find(PasswordField.class).get(0).setText("wrong-password");
        fire("Sign in");
        check(app.user==null);
        find(TextField.class).get(0).setText("test@sit.edu");
        find(PasswordField.class).get(0).setText("sample-password");
        fire("Sign in");
        check(app.user.role==model.Role.STUDENT);
        restartPersistenceCheck();
        guide();
        System.out.println("Prototype checks passed");
        Platform.exit();
    }
    static void later(Runnable action) {
        Platform.runLater(()->{
            try { action.run(); }
            catch(Throwable t){t.printStackTrace();System.exit(1);}
        });
    }
    public static void main(String[] args) { Platform.startup(()->later(PrototypeCheck::start)); }
}
