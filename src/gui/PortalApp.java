package gui;

import dao.CategoryDAO;
import dao.CommentDAO;
import dao.IdeaDAO;
import dao.IdeaMemberDAO;
import dao.ReviewDAO;
import dao.StatusHistoryDAO;
import dao.TeamDiscussionDAO;
import dao.TeamJoinRequestDAO;
import dao.TeamPlanDAO;
import dao.UserDAO;
import database.DatabaseConnection;
import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import model.Category;
import model.Role;
import model.TeamActionItem;
import model.TeamDiscussionMessage;
import model.TeamMilestone;
import model.TeamMember;
import model.TeamJoinRequest;
import model.User;
import security.PasswordHasher;
import static model.Role.*;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.*;
import java.util.stream.*;
import static gui.Workspace.*;
import static gui.Workspace.Status.*;
import static gui.Art.icon;

public class PortalApp extends Application {
    static final String INK="#172f37", MUTED="#60737d", GREEN="#067667", WHITE="#ffffff", RED="#b52e40";
    static final String DASH="Dashboard", MY="My Ideas", TEAMS="My Teams", BROWSE="Browse Ideas",
        SUBMIT="Submit an Idea", QUEUE="Review Queue", ALL="All Ideas", ASSIGNED="Assigned Ideas",
        USERS="Users", CATS="Categories", PROFILE="My Profile";
    static final String SUPER_ADMIN_EMAIL="barkoklord@gmail.com";
    static final double MAX=Double.MAX_VALUE;
    private static final Comparator<Person> PERSON_NAME_ORDER=Comparator
            .comparing((Person person)->person.name,String.CASE_INSENSITIVE_ORDER)
            .thenComparing(person->person.email,String.CASE_INSENSITIVE_ORDER);
    final Workspace db=new Workspace();
    final CategoryDAO categoryDAO=new CategoryDAO();
    final CommentDAO commentDAO=new CommentDAO();
    final IdeaDAO ideaDAO=new IdeaDAO();
    final IdeaMemberDAO ideaMemberDAO=new IdeaMemberDAO();
    final ReviewDAO reviewDAO=new ReviewDAO();
    final StatusHistoryDAO statusHistoryDAO=new StatusHistoryDAO();
    final TeamDiscussionDAO teamDiscussionDAO=new TeamDiscussionDAO();
    final TeamJoinRequestDAO teamJoinRequestDAO=new TeamJoinRequestDAO();
    final TeamPlanDAO teamPlanDAO=new TeamPlanDAO();
    final UserDAO userDAO=new UserDAO();
    final Map<Idea,Integer> persistedIdeaIds=new IdentityHashMap<>();
    Person user;
    int currentUserId;
    String page=DASH, keyword="", category="All categories", status="All statuses";
    StackPane root=new StackPane();
    VBox content;
    Stage stage;
    @Override public void start(Stage window) {
        stage=window;
        stage.setTitle("SIT Student Innovation Idea Portal");
        var scene=new WindowFrame(stage).create(root);
        scene.getStylesheets().add(getClass().getResource("portal.css").toExternalForm());
        stage.setScene(scene);
        try {
            DatabaseConnection.initialize();
            promoteExistingSuperAdmin();
        } catch (Exception e) {
            root.getChildren().setAll(label(
                "Could not initialize the account database: "+e.getMessage(),16,RED,true));
            stage.show();
            return;
        }
        auth(false);
        stage.show();
    }

    static Label label(String text,int size,String color,boolean bold) {
        Label l=new Label(text);
        l.setStyle("-fx-font-size:"+size+"px;-fx-text-fill:"+color+";-fx-font-weight:"+(bold?"bold":"normal")+";");
        l.setMinHeight(Region.USE_PREF_SIZE);
        return l;
    }
    static Label title(String text) { return label(text,19,INK,true); }
    static Label wrappedTitle(String text) { var l=title(text); l.setWrapText(true); return l; }
    static Label small(String text) { return label(text,13,MUTED,false); }
    static Label body(String text) {
        var l=label(text,15,"#435a63",false);
        l.setWrapText(true);
        l.setLineSpacing(4);
        return l;
    }
    static <T extends Region> T grow(T node) {
        HBox.setHgrow(node,Priority.ALWAYS);
        node.setMaxWidth(MAX);
        return node;
    }
    static <T extends Region> T width(T n,double w) {
        n.setMinWidth(w);
        n.setPrefWidth(w);
        n.setMaxWidth(w);
        return n;
    }
    static HBox row(double gap,Node... nodes) {
        HBox h=new HBox(gap,nodes);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }
    static VBox col(double gap,Node... nodes) {
        var v=new VBox(gap,nodes);
        v.setAlignment(Pos.CENTER_LEFT);
        return v;
    }
    static Region space() { return grow(new Region()); }
    static Region line() {
        Region r=new Region();
        r.setStyle("-fx-background-color:#e8edef;");
        r.setMinHeight(1);
        r.setPrefHeight(1);
        return r;
    }
    static VBox panel(Node... nodes) {
        var v=col(16,nodes);
        v.setPadding(new Insets(23));
        v.getStyleClass().add("panel");
        return v;
    }
    static Button button(String text,String style,String glyph,Runnable action) {
        Button b=new Button(text);
        if(!style.isEmpty()) b.getStyleClass().add(style);
        if(!glyph.isEmpty()) b.setGraphic(icon(glyph,style.equals("primary")?WHITE:GREEN,18));
        b.setOnAction(e->action.run());
        b.setMinSize(Region.USE_PREF_SIZE,Region.USE_PREF_SIZE);
        return b;
    }
    static Button primary(String text,Runnable action) { return button(text,"primary","",action); }
    static Button link(String text,Runnable action) { return button(text,"link","",action); }
    static Button clickable(HBox h,Runnable action) {
        Button b=button("","click","",action);
        b.setGraphic(h);
        h.prefWidthProperty().bind(b.widthProperty().subtract(4));
        b.setMinWidth(0);
        b.setPrefWidth(100);
        b.setMaxWidth(MAX);
        return b;
    }
    static StackPane tile(Node n,String bg,int size,int radius) {
        var s=width(new StackPane(n),size);
        s.setMinHeight(size);
        s.setMaxHeight(size);
        s.setStyle("-fx-background-color:"+bg+";-fx-background-radius:"+radius+";");
        return s;
    }
    static StackPane avatar(Person p,int size) {
        String[] words=p.name.split("\\s+");
        String initials=(""+words[0].charAt(0)+(words.length>1?words[words.length-1].charAt(0):"")).toUpperCase(Locale.ROOT);
        String[] colors={"#fbe4c9","#d9eee8","#e7e1fc","#dcebf9","#f9dfe5"};
        return tile(label(initials,size/3,INK,true),colors[Math.floorMod(p.name.charAt(0)-'H',5)],size,size);
    }
    static String role(Role r) { return r.name().charAt(0)+r.name().substring(1).toLowerCase(Locale.ROOT); }
    static String date(LocalDateTime t) { return t.format(DateTimeFormatter.ofPattern("MMM d, yyyy",Locale.ENGLISH)); }
    static String stamp(Event e) { return e.actor()+"   ·   "+date(e.time())+"   "+e.time().format(DateTimeFormatter.ofPattern("HH:mm")); }
    static Label badge(Status status) {
        String[] colors=switch(status){
            case SUBMITTED -> new String[]{"#e7f1ff","#255ca6"};
            case UNDER_REVIEW -> new String[]{"#fff3d6","#905b08"};
            case APPROVED -> new String[]{"#def6ea","#10734d"};
            case REJECTED -> new String[]{"#ffe6e9",RED};
        };
        var l=label(status.label,12,colors[1],true);
        l.setGraphic(tile(new Region(),colors[1],7,7));
        l.setGraphicTextGap(6);
        l.setStyle(l.getStyle()+"-fx-background-color:"+colors[0]+";-fx-background-radius:20;-fx-padding:5 10;");
        return l;
    }
    static StackPane symbol(Idea i) {
        String[] spec=switch(i.category){
            case "Agriculture" -> new String[]{"leaf","#dcf3e7","#18835d"};
            case "Education" -> new String[]{"book","#e6efff","#426cc9"};
            case "Environment" -> new String[]{"recycle","#eee8ff","#7253c5"};
            case "Technology & Software" -> new String[]{"bus","#def1f9","#287fa5"};
            case "Engineering" -> new String[]{"sun","#fff2d6","#ae7008"};
            default -> new String[]{"bulb","#e2f4ed",GREEN};
        };
        return tile(icon(spec[0],spec[2],23),spec[1],44,11);
    }
    static ScrollPane scroll(Region r) {
        var s=new ScrollPane(r);
        s.setFitToWidth(true);
        s.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return s;
    }
    // Rearrange the same controls so resizing preserves input, focus and validation.
    static GridPane columns(Region left,Region right,int percent,int breakpoint) {
        var grid=new GridPane();
        grid.setHgap(22);
        grid.setVgap(22);
        grid.add(left,0,0);
        grid.add(right,1,0);
        var first=new ColumnConstraints();
        var second=new ColumnConstraints();
        GridPane.setValignment(left,VPos.TOP);
        GridPane.setValignment(right,VPos.TOP);
        left.setMinWidth(0);
        right.setMinWidth(0);
        Consumer<Boolean> arrange=stacked->{
            GridPane.setColumnIndex(right,stacked?0:1);
            GridPane.setRowIndex(right,stacked?1:0);
            first.setPercentWidth(stacked?100:percent);
            second.setPercentWidth(100-percent);
            grid.getColumnConstraints().setAll(stacked?List.of(first):List.of(first,second));
        };
        arrange.accept(false);
        grid.widthProperty().addListener((o,old,width)->{
            boolean stacked=width.doubleValue()<breakpoint;
            if(stacked!=(old.doubleValue()<breakpoint) || old.doubleValue()==0) arrange.accept(stacked);
        });
        return grid;
    }
    Button nav(String text,String glyph) {
        var b=button(text,"nav","",()->go(text));
        b.setGraphic(icon(glyph,page.equals(text)?WHITE:"#c4ddda",20));
        if(page.equals(text)) b.getStyleClass().add("selected");
        b.setMaxWidth(MAX);
        return b;
    }
    VBox sidebar() {
        var sit=label("SIT",34,WHITE,true);
        sit.setStyle(sit.getStyle()+"-fx-font-family:serif;");
        var name=col(5,sit,label("Student Innovation\nIdea Portal",17,WHITE,true));
        name.setPadding(new Insets(10,12,25,12));
        var bar=width(col(7,name,nav(DASH,"home")),244);
        bar.setAlignment(Pos.TOP_LEFT);
        bar.setStyle("-fx-background-color:#103737;");
        bar.setPadding(new Insets(19,16,22,16));
        switch(user.role){
            case STUDENT -> bar.getChildren().addAll(nav(BROWSE,"browse"),nav(MY,"bulb"),nav(TEAMS,"team"));
            case HELPER -> bar.getChildren().add(nav(ASSIGNED,"bulb"));
            case ADMIN -> bar.getChildren().addAll(nav(QUEUE,"queue"),nav(ALL,"bulb"),nav(CATS,"categories"),nav(USERS,"team"));
        }
        var filler=new Region();
        VBox.setVgrow(filler,Priority.ALWAYS);
        var exit=button("Sign out","nav","",()->auth(false));
        exit.setGraphic(icon("exit","#d1e0df",20));
        exit.setMaxWidth(MAX);
        var divider=line();
        divider.setOpacity(.16);
        bar.getChildren().addAll(filler,divider,exit);
        var compact=root.widthProperty().lessThan(1190);
        var size=Bindings.when(compact).then(78).otherwise(244);
        bar.minWidthProperty().bind(size);
        bar.prefWidthProperty().bind(size);
        bar.maxWidthProperty().bind(size);
        bar.paddingProperty().bind(Bindings.when(compact).then(new Insets(16,10,16,10)).otherwise(bar.getPadding()));
        name.visibleProperty().bind(compact.not());
        name.managedProperty().bind(name.visibleProperty());
        for(Node node:bar.getChildren()) if(node instanceof Button b) {
            b.setTooltip(new Tooltip(b.getText()));
            b.setAccessibleText(b.getText());
            b.contentDisplayProperty().bind(Bindings.when(compact).then(ContentDisplay.GRAPHIC_ONLY).otherwise(ContentDisplay.LEFT));
        }
        return bar;
    }
    Button identity() {
        var details=col(1,label(user.name,13,GREEN,true),small(role(user.role)));
        details.setMaxWidth(230);
        var profile=button("", "profile-identity", "", ()->go(PROFILE));
        profile.setGraphic(row(11,avatar(user,40),details));
        profile.setAccessibleText("Open profile for "+user.name);
        profile.setTooltip(new Tooltip("Open profile"));
        return profile;
    }
    void shell(String heading) {
        var date=LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy",Locale.ENGLISH));
        var divider=width(new Region(),1);
        divider.setStyle("-fx-background-color:#e0e7e9;");
        divider.setMaxHeight(34);
        var calendar=row(9,icon("calendar",MUTED,17),small(date));
        var top=row(24,label(heading,24,INK,true),space(),calendar,divider,identity());
        for(Node item:List.of(calendar,divider)) {
            item.visibleProperty().bind(root.widthProperty().greaterThanOrEqualTo(1240));
            item.managedProperty().bind(item.visibleProperty());
        }
        top.setPadding(new Insets(0,160,0,36));
        top.setPrefHeight(82);
        top.setStyle("-fx-background-color:white;-fx-border-color:#e1e7e9;-fx-border-width:0 0 1 0;");
        content=col(22);
        content.paddingProperty().bind(Bindings.when(root.widthProperty().lessThan(1050))
            .then(new Insets(18)).otherwise(new Insets(28,36,30,36)));
        var center=new BorderPane(scroll(content),top,null,null,null);
        root.getChildren().setAll(row(0,sidebar(),grow(center)));
    }
    void go(String target) {
        page=target;
        keyword="";
        category="All categories";
        status="All statuses";
        render();
    }
    void render() {
        shell(page);
        switch(page) {
            case DASH -> dashboard();
            case SUBMIT -> submitForm();
            case PROFILE -> profile();
            case USERS,CATS -> manage();
            default -> listing();
        }
    }
    List<Idea> select(String view) {
        return db.ideas.stream().filter(i->i.canRead(user)).filter(i->switch(view){
            case MY -> i.author==user;
            case TEAMS -> i.team.contains(user) && i.author!=user;
            case QUEUE -> i.open();
            default -> true;
        }).toList();
    }
    private List<Idea> loadPersistedIdeas(String view) throws SQLException {
        if((view.equals(MY) || view.equals(TEAMS) || view.equals(ASSIGNED)) && currentUserId<=0) {
            throw new SQLException("The signed-in user ID is unavailable.");
        }

        List<model.Idea> records=view.equals(MY)
                ? ideaDAO.findBySubmitterId(currentUserId)
                : ideaDAO.findAll();
        Map<Integer,Person> peopleById=new HashMap<>();
        Map<Integer,String> categoriesById=new HashMap<>();
        Set<Idea> usedPreviews=Collections.newSetFromMap(new IdentityHashMap<>());
        List<Idea> ideas=new ArrayList<>();

        for(model.Idea record:records) {
            Person author=personForId(record.getSubmittedByUserId(),peopleById);
            String categoryName=categoriesById.get(record.getCategoryId());
            if(categoryName==null) {
                var storedCategory=categoryDAO.findById(record.getCategoryId());
                if(storedCategory.isEmpty()) {
                    throw new SQLException("Category not found for idea " + record.getIdeaId());
                }
                categoryName=storedCategory.get().getCategoryName();
                categoriesById.put(record.getCategoryId(),categoryName);
            }

            Idea preview=db.ideas.stream()
                    .filter(candidate->!usedPreviews.contains(candidate)
                            && candidate.author==author
                            && candidate.title.equals(record.getTitle())
                            && candidate.description.equals(record.getDescription()))
                    .findFirst()
                    .orElse(null);
            if(preview==null) {
                if(record.getCreatedAt()==null) {
                    throw new SQLException("Creation time missing for idea " + record.getIdeaId());
                }
                preview=new Idea(author,record.getTitle(),record.getDescription(),
                        categoryName,record.getCreatedAt());
                db.ideas.add(preview);
            } else {
                preview.title=record.getTitle();
                preview.description=record.getDescription();
                preview.category=categoryName;
            }

            if(record.getCreatedAt()==null) {
                throw new SQLException("Creation time missing for idea " + record.getIdeaId());
            }
            try {
                preview.status=Status.valueOf(record.getStatus());
            } catch(IllegalArgumentException e) {
                throw new SQLException("Invalid status for idea " + record.getIdeaId(),e);
            }
            preview.helper=record.getHelperId()==null
                    ? null
                    : personForId(record.getHelperId(),peopleById);
            preview.team.clear();
            preview.team.add(author);
            for(TeamMember member:ideaMemberDAO.findByIdeaId(record.getIdeaId())) {
                preview.team.add(personForId(member.getUserId(),peopleById));
            }
            preview.history.clear();
            boolean hasInitialEvent=false;
            for(model.StatusHistory entry:statusHistoryDAO.findByIdeaId(record.getIdeaId())) {
                Status next=Status.valueOf(entry.getNewStatus().name());
                Person actor=entry.getAdminId()==null
                        ? author
                        : personForId(entry.getAdminId(),peopleById);
                String text=entry.getOldStatus()==null
                        ? next.toString()
                        : Status.valueOf(entry.getOldStatus().name())+" → "+next;
                preview.history.add(new Event(text,actor,entry.getChangedAt()));
                if(entry.getOldStatus()==null) hasInitialEvent=true;
            }
            if(!hasInitialEvent) {
                preview.history.add(0,new Event(SUBMITTED.toString(),author,record.getCreatedAt()));
            }
            preview.feedback.clear();
            List<model.Comment> comments=commentDAO.getCommentsForIdea(record.getIdeaId());
            Collections.reverse(comments);
            for(model.Comment comment:comments) {
                preview.feedback.add(new Event(comment.getCommentText(),
                        personForId(comment.getAdminId(),peopleById),comment.getCreatedAt()));
            }
            usedPreviews.add(preview);
            persistedIdeaIds.put(preview,record.getIdeaId());
            ideas.add(preview);
        }
        return ideas.stream().filter(idea->switch(view) {
            case MY -> idea.author==user;
            case TEAMS -> idea.team.contains(user) && idea.author!=user;
            case ASSIGNED -> idea.helper==user;
            case QUEUE -> idea.open();
            default -> true;
        }).toList();
    }

    private Person personForId(int userId,Map<Integer,Person> peopleById) throws SQLException {
        Person person=peopleById.get(userId);
        if(person!=null) return person;

        var storedUser=userDAO.findById(userId);
        if(storedUser.isEmpty()) {
            throw new SQLException("User not found for idea: " + userId);
        }
        person=personForUser(storedUser.get());
        peopleById.put(userId,person);
        return person;
    }

    private Person personForUser(User account) {
        Person person=db.people.stream()
                .filter(candidate->candidate.email.equalsIgnoreCase(account.getEmail()))
                .findFirst()
                .orElse(null);
        if(person==null) {
            person=new Person(account.getFullName(),account.getEmail(),"",account.getRole());
            db.people.add(person);
        } else {
            person.name=account.getFullName();
            person.role=account.getRole();
        }
        return person;
    }

    private List<Person> loadHelpers() throws SQLException {
        List<Person> helpers=new ArrayList<>();
        for(User account:userDAO.findByRole(HELPER)) {
            helpers.add(personForUser(account));
        }
        return helpers;
    }

    Button submitButton() { return button(SUBMIT,"primary","plus",()->go(SUBMIT)); }
    StackPane hero() {
        var intro=col(11,label("Welcome back, "+user.name.split(" ")[0]+"!",30,INK,true),
            label("Here’s what’s happening with your ideas and teams.",15,"#416261",false),
            row(0,submitButton()));
        intro.setMaxWidth(440);
        StackPane.setAlignment(intro,Pos.CENTER_LEFT);
        intro.setAlignment(Pos.CENTER_LEFT);
        intro.setPadding(new Insets(0,0,0,32));
        VBox.setMargin(intro.getChildren().get(2),new Insets(10,0,0,0));
        var art=new Art().campus();
        var picture=new Group(art);
        var hero=new StackPane(picture,intro);
        var scale=Bindings.min(1,Bindings.max(.4,hero.widthProperty().subtract(360).divide(560)));
        var transform=new javafx.scene.transform.Scale();
        transform.xProperty().bind(scale);
        transform.yProperty().bind(scale);
        art.getTransforms().add(transform);
        StackPane.setAlignment(picture,Pos.BOTTOM_RIGHT);
        hero.setMinHeight(200);
        hero.setMinWidth(0);
        hero.setStyle("-fx-background-color:linear-gradient(to right,#e1f5ee,#cbece1);-fx-background-radius:16;");
        var clip=new javafx.scene.shape.Rectangle();
        clip.widthProperty().bind(hero.widthProperty());
        clip.heightProperty().bind(hero.heightProperty());
        clip.setArcWidth(32);
        clip.setArcHeight(32);
        hero.setClip(clip);
        return hero;
    }
    HBox section(String name,int count) {
        var n=label(""+count,13,GREEN,true);
        n.setStyle(n.getStyle()+"-fx-background-color:#e8f5f0;-fx-padding:3 8;-fx-background-radius:9;");
        return row(10,title(name),n,space(),link("View all",()->go(name)));
    }
    Node empty(String text) {
        var box=row(12,icon("bulb",GREEN,22),body(text));
        box.setPadding(new Insets(18,0,18,0));
        return box;
    }
    VBox summary(String name) throws SQLException {
        var items=loadPersistedIdeas(name);
        var v=panel(section(name,items.size()));
        v.setSpacing(0);
        v.setPadding(new Insets(19,22,12,22));
        VBox.setMargin(v.getChildren().get(0),new Insets(0,0,10,0));
        if(items.isEmpty()) v.getChildren().add(empty(name.equals(MY)?"Your submitted ideas will appear here.":"Browse ideas to join your first team."));
        for(Idea i:items.stream().limit(3).toList()){
            boolean team=name.equals(TEAMS);
            var text=col(5,label(i.title,15,INK,true),small(team?i.team.size()+" members":i.category));
            text.setMinWidth(0);
            var r=row(14,symbol(i),grow(text));
            if(team) {
                HBox faces=row(-7);
                for(Person p:i.team.stream().sorted(PERSON_NAME_ORDER).limit(3).toList()){
                    var a=avatar(p,30);
                    a.setStyle(a.getStyle()+"-fx-border-color:white;-fx-border-width:2;-fx-border-radius:30;");
                    faces.getChildren().add(a);
                }
                r.getChildren().add(faces);
            } else r.getChildren().add(width(row(0,badge(i.status)),125));
            r.getChildren().add(icon("right",MUTED,16));
            r.setPrefHeight(team && items.size()<3?91:76);
            if(i!=items.get(0)) v.getChildren().add(line());
            v.getChildren().add(clickable(r,()->detail(i)));
        }
        if(name.equals(TEAMS) && items.size()<3){
            var browse=button("Browse Ideas","link","browse",()->go(BROWSE));
            var r=row(0,browse);
            r.setAlignment(Pos.CENTER);
            r.setPrefHeight(50);
            v.getChildren().addAll(line(),r);
        }
        return v;
    }
    void dashboard() {
        try {
            if(user.role!=STUDENT){ staff(); return; }
        } catch(SQLException e) {
            var failure=error();
            failure.setText("Could not load dashboard ideas: "+e.getMessage());
            content.getChildren().add(panel(failure));
            return;
        }
        VBox ideas;
        VBox teams;
        try {
            ideas=summary(MY);
            teams=summary(TEAMS);
        } catch(SQLException e) {
            var failure=error();
            failure.setText("Could not load dashboard ideas: "+e.getMessage());
            content.getChildren().add(panel(failure));
            return;
        }
        var cards=columns(ideas,teams,58,930);
        ideas.setAlignment(Pos.TOP_LEFT);
        teams.setAlignment(Pos.TOP_LEFT);
        var activity=panel(title("Recent Activity"));
        activity.setPadding(new Insets(20,23,12,23));
        activity.setSpacing(5);
        for(var a:db.feed.stream().filter(a->a.idea().team.contains(user)&&(a.audience()==null||a.audience()==user)).limit(3).toList()){
            var age=java.time.Duration.between(a.time(),LocalDateTime.now());
            String time=age.toDays()>0?age.toDays()+"d ago":age.toHours()>0?age.toHours()+"h ago":age.toMinutes()>0?age.toMinutes()+"m ago":"Just now";
            var text=row(0,label(a.description(),14,MUTED,false),label(a.idea().title,14,INK,true));
            text.setMinWidth(0);
            var r=row(13,tile(icon(a.icon(),GREEN,16),"#e9f6f1",32,20),grow(text),small(time));
            r.setPrefHeight(43);
            activity.getChildren().add(clickable(r,()->detail(a.idea())));
        }
        if(activity.getChildren().size()==1) activity.getChildren().add(empty("New team activity will appear here."));
        content.getChildren().addAll(hero(),cards,activity);
    }
    static TextField input(String prompt) {
        var t=new TextField();
        t.setPromptText(prompt);
        return t;
    }
    static VBox field(String text,Control control) {
        control.setMaxWidth(MAX);
        return col(8,label(text,14,INK,true),control);
    }
    static <T> ComboBox<T> combo(Collection<T> items,T value) {
        ComboBox<T> c=new ComboBox<>();
        c.getItems().setAll(items);
        c.setValue(value);
        c.setVisibleRowCount(10);
        return c;
    }
    static Label error() {
        Label l=label("",13,RED,true);
        l.setWrapText(true);
        l.visibleProperty().bind(l.textProperty().isNotEmpty());
        l.managedProperty().bind(l.visibleProperty());
        return l;
    }
    void toast(String text) {
        var t=row(10,icon("check",WHITE,18),label(text,14,WHITE,true));
        t.setMaxSize(Region.USE_PREF_SIZE,Region.USE_PREF_SIZE);
        t.setStyle("-fx-padding:14 21;-fx-background-color:#12594c;-fx-background-radius:10;");
        StackPane.setAlignment(t,Pos.BOTTOM_CENTER);
        StackPane.setMargin(t,new Insets(25));
        root.getChildren().add(t);
        var timer=new PauseTransition(Duration.seconds(3));
        timer.setOnFinished(e->root.getChildren().remove(t));
        timer.play();
    }
    void auth(boolean register) {
        user=null;
        currentUserId=0;
        var email=input("name@sit.edu");
        var pass=new PasswordField();
        pass.setPromptText(register?"At least 8 characters":"Enter your password");
        var confirmation=new PasswordField();
        confirmation.setPromptText("Confirm your password");
        var name=input("First and last name");
        var err=error();
        var form=width(panel(label(register?"Create an account":"Sign in",28,INK,true),
            body(register?"Registration creates a student account. Staff roles are assigned by an admin.":"Use your portal email and password to continue.")),460);
        form.setMaxHeight(Region.USE_PREF_SIZE);
        if(register) form.getChildren().addAll(
            field("Full name",name),field("Email",email),field("Password",pass),
            field("Confirm password",confirmation));
        var action=primary(register?"Create account":"Sign in",()->{
            var address=email.getText().strip().toLowerCase(Locale.ROOT);
            char[] password=pass.getText().toCharArray();
            char[] repeated=confirmation.getText().toCharArray();
            try {
                if(register && (name.getText().isBlank()||name.getText().length()>100)) {
                    err.setText("Enter your full name in 100 characters or fewer.");
                } else if(!address.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || address.length()>255) {
                    err.setText("Enter a valid email address.");
                } else if(password.length==0 || register && password.length<8) {
                    err.setText(register?"Use at least 8 characters.":"Enter your password.");
                } else if(register && !Arrays.equals(password,repeated)) {
                    err.setText("Passwords do not match.");
                } else if(register && userDAO.findByEmail(address).isPresent()) {
                    err.setText("This email is registered. Sign in instead.");
                } else {
                    User account;
                    if(register) {
                        User createdAccount=new User(
                                name.getText().strip(),address,PasswordHasher.hash(password),STUDENT);
                        if(!userDAO.saveUser(createdAccount)) {
                            err.setText("The account could not be created.");
                            return;
                        }
                        var savedAccount=userDAO.findByEmail(address);
                        if(savedAccount.isEmpty()) {
                            err.setText("The account was created but could not be loaded.");
                            return;
                        }
                        account=savedAccount.get();
                    } else {
                        var found=userDAO.findByEmail(address);
                        if(found.isEmpty() || !PasswordHasher.verify(password,found.get().getPasswordHash())) {
                            err.setText("Email or password is incorrect. Try again.");
                            return;
                        }
                        account=found.get();
                    }
                    User enforcedAccount=enforceSuperAdminRole(account);

                    currentUserId=enforcedAccount.getUserId();
                    user=db.people.stream()
                        .filter(person->person.email.equalsIgnoreCase(enforcedAccount.getEmail()))
                        .findFirst()
                        .orElseGet(()->new Person(enforcedAccount.getFullName(),
                                enforcedAccount.getEmail(),"",enforcedAccount.getRole()));
                    user.name=enforcedAccount.getFullName();
                    user.role=enforcedAccount.getRole();
                    if(!db.people.contains(user)) db.people.add(user);
                    go(DASH);
                    if(register) toast("Student account created");
                }
            } catch(SQLException | GeneralSecurityException | IllegalArgumentException e) {
                err.setText("Could not complete sign-in: "+e.getMessage());
            } finally {
                Arrays.fill(password,'\0');
                Arrays.fill(repeated,'\0');
                pass.clear();
                confirmation.clear();
            }
        });
        action.setMaxWidth(MAX);
        action.setDefaultButton(true);
        var toggle=row(3,small(register?"Already registered?":"New to the portal?"),link(register?"Sign in":"Create an account",()->auth(!register)));
        toggle.setAlignment(Pos.CENTER);
        if(!register) form.getChildren().addAll(field("Email",email),field("Password",pass));
        form.getChildren().addAll(err,action,toggle);
        if(!register) {
            form.getChildren().addAll(line(),label("Staff roles are assigned by an admin.",13,MUTED,true));
        }
        var campus=new Art().campus();
        var picture=new Group(campus);
        var heading=label("Student Innovation\nIdea Portal",42,INK,true);
        var brand=col(14,label("SIT",40,GREEN,true),heading,picture);
        var layout=row(0,brand,form);
        var shortWindow=root.heightProperty().lessThan(680);
        layout.paddingProperty().bind(Bindings.when(shortWindow)
            .then(new Insets(6,20,6,20)).otherwise(new Insets(20)));
        form.paddingProperty().bind(Bindings.when(shortWindow)
            .then(new Insets(14,34,14,34)).otherwise(new Insets(34)));
        form.spacingProperty().bind(Bindings.when(shortWindow).then(8).otherwise(16));
        layout.setAlignment(Pos.CENTER);
        var compact=layout.widthProperty().lessThan(1120);
        layout.spacingProperty().bind(Bindings.when(compact).then(20).otherwise(60));
        heading.styleProperty().bind(Bindings.when(compact)
            .then(heading.getStyle()+"-fx-font-size:24px;").otherwise(heading.getStyle()));
        var scale=new javafx.scene.transform.Scale();
        scale.xProperty().bind(Bindings.min(1,Bindings.max(.4,layout.widthProperty().subtract(540).divide(560))));
        scale.yProperty().bind(scale.xProperty());
        campus.getTransforms().add(scale);
        var viewport=scroll(layout);
        viewport.setFitToHeight(true);
        viewport.setStyle("-fx-padding:40 0 0 0;-fx-background-color:linear-gradient(to bottom right,#dff4ed,#f5f8f7);");
        root.getChildren().setAll(viewport);
    }
    void profile() {
        if(currentUserId<=0) {
            content.getChildren().add(panel(body("Your account could not be identified. Sign in again.")));
            return;
        }

        User account;
        try {
            account=userDAO.findById(currentUserId)
                    .orElseThrow(()->new SQLException("The signed-in account could not be found."));
        } catch(SQLException e) {
            var failure=error();
            failure.setText("Could not load your profile: "+e.getMessage());
            content.getChildren().add(panel(failure));
            return;
        }

        var displayName=input("Your display name");
        displayName.setText(account.getFullName());
        var bio=new TextArea();
        bio.setPromptText("A short introduction (up to 500 characters)");
        bio.setWrapText(true);
        bio.setPrefRowCount(5);
        bio.setText(account.getBio());
        var department=combo(User.DEPARTMENTS,account.getDepartment());
        var currentPassword=new PasswordField();
        currentPassword.setPromptText("Required only to change your password");
        var newPassword=new PasswordField();
        newPassword.setPromptText("At least 8 characters");
        var confirmPassword=new PasswordField();
        confirmPassword.setPromptText("Re-enter your new password");
        var failure=error();
        var save=primary("Save profile",()->{
            char[] current=currentPassword.getText().toCharArray();
            char[] next=newPassword.getText().toCharArray();
            char[] confirmation=confirmPassword.getText().toCharArray();
            try {
                String name=displayName.getText().strip();
                String biography=bio.getText().strip();
                boolean changingPassword=current.length>0 || next.length>0 || confirmation.length>0;
                if(name.isBlank() || name.length()>100) {
                    failure.setText("Enter a display name of 1–100 characters.");
                } else if(biography.length()>500) {
                    failure.setText("Keep your bio to 500 characters or fewer.");
                } else if(department.getValue()==null) {
                    failure.setText("Select your department.");
                } else if(changingPassword && current.length==0) {
                    failure.setText("Enter your current password to change it.");
                } else if(changingPassword && next.length<8) {
                    failure.setText("Use at least 8 characters for your new password.");
                } else if(changingPassword && !Arrays.equals(next,confirmation)) {
                    failure.setText("The new passwords do not match.");
                } else {
                    var stored=userDAO.findById(currentUserId)
                            .orElseThrow(()->new SQLException("The signed-in account could not be found."));
                    if(changingPassword && !PasswordHasher.verify(current,stored.getPasswordHash())) {
                        failure.setText("Your current password is incorrect.");
                        return;
                    }
                    String updatedHash=changingPassword?PasswordHasher.hash(next):null;
                    if(!userDAO.updateProfile(currentUserId,name,biography,
                            department.getValue(),updatedHash)) {
                        throw new SQLException("The profile could not be saved.");
                    }
                    user.name=name;
                    go(PROFILE);
                    toast("Profile saved");
                }
            } catch(SQLException | GeneralSecurityException | IllegalArgumentException e) {
                failure.setText("Could not save your profile: "+e.getMessage());
            } finally {
                Arrays.fill(current,'\0');
                Arrays.fill(next,'\0');
                Arrays.fill(confirmation,'\0');
                currentPassword.clear();
                newPassword.clear();
                confirmPassword.clear();
            }
        });
        var profileForm=panel(
                title("Your profile"),
                body("Your name and department appear with your ideas and team activity."),
                small("Email: "+account.getEmail()+"   ·   Role: "+role(account.getRole())),
                field("Display name",displayName),
                field("Bio",bio),
                small("Keep your bio to 500 characters."),
                field("Department",department),
                line(),
                label("Change password (optional)",14,INK,true),
                field("Current password",currentPassword),
                field("New password",newPassword),
                field("Confirm new password",confirmPassword),
                failure,
                row(0,space(),save));
        profileForm.setMaxWidth(780);
        content.getChildren().add(profileForm);
    }
    void submitForm() {
        var name=input("Give your idea a clear title");
        var desc=new TextArea();
        desc.setWrapText(true);
        desc.setPromptText("What problem are you solving, and how will your idea work?");
        desc.setPrefRowCount(8);
        List<Category> availableCategories;
        try {
            availableCategories=categoryDAO.getAllCategories();
        } catch(SQLException e) {
            var failure=error();
            failure.setText("Could not load categories: "+e.getMessage());
            content.getChildren().add(panel(title("Idea information"),failure));
            return;
        }
        var categoryNames=availableCategories.stream().map(Category::getCategoryName).toList();
        var cat=combo(categoryNames,null);
        cat.getItems().add("Other");
        cat.setPromptText("Select a category");
        var other=input("New category name");
        var extra=field("Category name",other);
        extra.visibleProperty().bind(cat.valueProperty().isEqualTo("Other"));
        extra.managedProperty().bind(extra.visibleProperty());
        var err=error();
        var save=primary("Submit Idea",()->{
            String c=extra.isVisible()?other.getText().strip():cat.getValue();
            if(name.getText().isBlank() || name.getLength()>200) err.setText("Enter a title of up to 200 characters.");
            else if(desc.getText().isBlank()) err.setText("Describe your idea before submitting.");
            else if(c==null || !validCategory(c)) err.setText("Choose a category or enter a specific name of up to 50 characters.");
            else {
                if(currentUserId<=0) {
                    err.setText("Your account could not be identified. Sign in again.");
                    return;
                }
                try {
                    var selectedCategory=categoryDAO.findByName(c);
                    if(selectedCategory.isEmpty()) {
                        if(!extra.isVisible() || !categoryDAO.saveCategory(new Category(c))) {
                            err.setText("The selected category could not be saved.");
                            return;
                        }
                        selectedCategory=categoryDAO.findByName(c);
                    }
                    if(selectedCategory.isEmpty()) {
                        err.setText("The selected category could not be loaded.");
                        return;
                    }

                    String titleText=name.getText().strip();
                    String descriptionText=desc.getText().strip();
                    model.Idea idea=new model.Idea(titleText,descriptionText,
                            selectedCategory.get().getCategoryId(),currentUserId);
                    var savedIdeaId=ideaDAO.saveIdeaAndReturnId(idea);
                    if(savedIdeaId.isEmpty()) {
                        err.setText("The idea could not be saved.");
                        return;
                    }

                    var preview=db.submit(user,titleText,descriptionText,
                            selectedCategory.get().getCategoryName());
                    persistedIdeaIds.put(preview,savedIdeaId.getAsInt());
                    page=MY;
                    keyword=""; category="All categories"; status="All statuses";
                    detail(preview);
                    toast("Idea submitted • You’re on the team");
                } catch(SQLException e) {
                    err.setText("Could not submit idea: "+e.getMessage());
                }
            }
        });
        var form=panel(title("Idea information"),line(),field("Title",name),field("Description",desc),field("Category",cat),extra,err,
            row(12,space(),button("Cancel","","",()->go(DASH)),save));
        var info=width(panel(title("After submission"),badge(SUBMITTED),body("You’ll automatically join the team. Track the review and read admin feedback in My Ideas.")),300);
        info.setMaxWidth(MAX);
        var layout=columns(form,info,70,880);
        layout.setAlignment(Pos.TOP_LEFT);
        info.setMaxHeight(Region.USE_PREF_SIZE);
        content.getChildren().add(layout);
    }
    void staff() throws SQLException {
        if(user.role==HELPER) {
            var assigned=loadPersistedIdeas(ASSIGNED);
            content.getChildren().addAll(row(12,title("Assigned to you"),space(),link("View all",()->go(ASSIGNED))),
                body("Open an idea to view its full description, team and review history."));
            if(assigned.isEmpty()) content.getChildren().add(empty("No ideas assigned yet."));
            for(Idea i:assigned){
                var feedback=i.feedback.isEmpty()?"No admin feedback yet.":i.feedback.get(0).text();
                content.getChildren().add(panel(row(12,symbol(i),grow(wrappedTitle(i.title)),badge(i.status),link("View idea",()->detail(i))),
                    line(),body("Team  •  "+members(i)),label("Latest admin feedback",14,INK,true),body(feedback)));
            }
            return;
        }
        var allIdeas=loadPersistedIdeas(ALL);
        var counts=new TilePane(12,12);
        for(Status s:Status.values()){
            var card=panel(badge(s),label(""+allIdeas.stream().filter(i->i.status==s).count(),30,INK,true));
            card.prefWidthProperty().bind(Bindings.when(counts.widthProperty().lessThan(790))
                .then(counts.widthProperty().subtract(14).divide(2)).otherwise(counts.widthProperty().subtract(40).divide(4)));
            counts.getChildren().add(grow(card));
        }
        content.getChildren().add(counts);
        for(String view:List.of(QUEUE,ALL)){
            var items=new ArrayList<>(loadPersistedIdeas(view));
            // The review queue is processed FIFO; recent submissions stay newest-first.
            if(view.equals(QUEUE)) Collections.reverse(items);
            var v=panel(row(10,title(view.equals(QUEUE)?QUEUE:"Recent Submissions"),small(view.equals(QUEUE)?"Oldest first":"Newest first"),space(),link("View all",()->go(view))));
            v.setSpacing(15);
            if(items.isEmpty()) v.getChildren().add(empty("Nothing waiting for review."));
            for(Idea i:items.stream().limit(3).toList()) v.getChildren().add(clickable(row(14,symbol(i),grow(col(4,label(i.title,15,INK,true),small(i.category))),
                small(i.author.name),small(date(i.history.get(0).time())),width(row(0,badge(i.status)),145),icon("right",GREEN,18)),()->detail(i)));
            content.getChildren().add(v);
        }
    }
    String members(Idea i) {
        return i.team.stream().sorted(PERSON_NAME_ORDER)
                .map(p->p.name).collect(Collectors.joining(", "));
    }
    void listing() {
        boolean persistedView=Set.of(MY,TEAMS,BROWSE,QUEUE,ALL,ASSIGNED).contains(page);
        List<Idea> sourceIdeas;
        List<String> categoryOptions;
        Map<Integer,TeamJoinRequest.Status> joinRequestStatuses;
        try {
            sourceIdeas=persistedView ? loadPersistedIdeas(page) : select(page);
            categoryOptions=persistedView
                    ? categoryDAO.getAllCategories().stream().map(Category::getCategoryName).toList()
                    : db.categories;
            joinRequestStatuses=user.role==STUDENT
                    ? teamJoinRequestDAO.findStatusesByUserId(currentUserId)
                    : Map.of();
        } catch(SQLException e) {
            var failure=error();
            failure.setText("Could not load ideas: "+e.getMessage());
            content.getChildren().add(panel(failure));
            return;
        }

        String searchHint="Search by title, description or submitter";
        var search=new TextField();
        search.setAccessibleText(searchHint);
        search.setTooltip(new Tooltip(searchHint));
        search.promptTextProperty().bind(Bindings.when(search.widthProperty().lessThan(340))
            .then("Search ideas").otherwise(searchHint));
        search.setText(keyword);
        var cats=combo(categoryOptions,category);
        cats.getItems().add(0,"All categories");
        cats.setValue(category);
        var states=combo(Arrays.stream(Status.values()).filter(s->!page.equals(QUEUE)||s==SUBMITTED||s==UNDER_REVIEW).map(Status::toString).toList(),status);
        states.getItems().add(0,"All statuses");
        states.setValue(status);
        var filters=new FlowPane(12,12,icon("search",MUTED,20),search,width(cats,258),width(states,175),link("Reset",()->go(page)));
        search.prefWidthProperty().bind(Bindings.max(216,filters.widthProperty().subtract(user.role==STUDENT && !page.equals(TEAMS)?780:590)));
        search.setMinWidth(95);
        if(user.role==STUDENT && !page.equals(TEAMS)) filters.getChildren().add(submitButton());
        var results=col(14);
        Runnable refresh=()->{
            keyword=search.getText();
            category=cats.getValue();
            status=states.getValue();
            var items=new ArrayList<>(sourceIdeas.stream().filter(i->(category.equals("All categories")||category.equals(i.category))
                && (status.equals("All statuses")||status.equals(i.status.label))
                && (i.title+" "+i.description+" "+i.author.name).toLowerCase(Locale.ROOT).contains(keyword.strip().toLowerCase(Locale.ROOT))).toList());
            // IdeaDAO returns newest first; keep the filtered review queue oldest first.
            if(page.equals(QUEUE)) Collections.reverse(items);
            results.getChildren().setAll(small(items.size()+(items.size()==1?" idea":" ideas")));
            if(items.isEmpty()) results.getChildren().add(panel(empty(sourceIdeas.isEmpty()?"No ideas here yet.":"No matching ideas. Try another keyword or reset the filters.")));
            for(Idea i:items){
                var actions=row(12,grow(small(i.category+"   •   "+i.author+"   •   "+i.team.size()+" "+(i.team.size()==1?"member":"members"))),
                    link(user.role==ADMIN && i.open()?"Review idea":"View idea",()->detail(i)));
                if(user.role==STUDENT && !i.team.contains(user)) {
                    Integer ideaId=persistedIdeaIds.get(i);
                    TeamJoinRequest.Status requestStatus=ideaId==null?null:joinRequestStatuses.get(ideaId);
                    if(requestStatus==TeamJoinRequest.Status.PENDING) {
                        actions.getChildren().add(small("Request pending"));
                    } else {
                        actions.getChildren().add(primary("Request to join",()->join(i)));
                    }
                }
                var text=label(i.description.replace('\n',' '),14,MUTED,false);
                text.setMinWidth(0);
                var item=panel(row(13,symbol(i),grow(wrappedTitle(i.title)),badge(i.status)),text,actions);
                item.setSpacing(9);
                item.setPadding(new Insets(16,22,16,22));
                results.getChildren().add(item);
            }
        };
        search.textProperty().addListener((o,a,b)->refresh.run());
        cats.setOnAction(e->refresh.run());
        states.setOnAction(e->refresh.run());
        content.getChildren().addAll(filters,results);
        var loading=new ProgressIndicator();
        loading.setMaxSize(22,22);
        results.getChildren().add(row(12,loading,small("Loading ideas…")));
        var owner=content;
        javafx.application.Platform.runLater(()->{if(content==owner && user!=null) refresh.run();});
    }
    void dialog(String heading,String message,String accept,boolean dangerous,Node extra,Runnable action) {
        StackPane veil=new StackPane();
        var base=root.getChildren().get(0);
        root.getChildren().setAll(base);
        base.setDisable(true);
        base.setOpacity(1);
        Runnable close=()->{root.getChildren().remove(veil);base.setDisable(false);};
        var cancel=button("Cancel","","",close);
        cancel.setCancelButton(true);
        var ok=button(accept,dangerous?"danger":"primary","",()->{close.run();action.run();});
        var box=width(panel(title(heading),body(message)),460);
        if(extra!=null) box.getChildren().add(extra);
        box.getChildren().add(row(10,space(),cancel,ok));
        box.setMaxHeight(Region.USE_PREF_SIZE);
        veil.setStyle("-fx-background-color:rgba(8,30,35,0.42);");
        veil.getChildren().add(box);
        root.getChildren().add(veil);
        cancel.requestFocus();
    }
    void join(Idea i) {
        dialog("Request to join?","The creator of “"+i.title+"” must approve your request before you join the team.","Request to join",false,null,()->{
            try {
                Integer ideaId=persistedIdeaIds.get(i);
                if(ideaId==null) {
                    throw new SQLException("The idea could not be identified. Reload it and try again.");
                }
                if(currentUserId<=0) {
                    throw new SQLException("The signed-in user ID is unavailable.");
                }
                if(!teamJoinRequestDAO.requestToJoin(ideaId,currentUserId)) {
                    throw new SQLException("The request could not be saved. You may already be a member or have a pending request.");
                }
                render();
                toast("Join request sent to the idea creator");
            } catch(SQLException | IllegalArgumentException e) {
                detailError(i,"Could not join this team: "+e.getMessage());
            }
        });
    }
    private void decideJoinRequest(Idea idea,TeamJoinRequest request,boolean approve) {
        try {
            boolean changed=approve
                    ? teamJoinRequestDAO.approve(request.getIdeaId(),request.getUserId(),currentUserId)
                    : teamJoinRequestDAO.reject(request.getIdeaId(),request.getUserId(),currentUserId);
            if(!changed) {
                throw new SQLException("The request is no longer pending or this account is not the idea creator.");
            }
            render();
            toast(approve?"Student added to the team":"Join request declined");
        } catch(SQLException e) {
            detailError(idea,"Could not update the join request: "+e.getMessage());
        }
    }
    private void addStudentToTeam(Idea idea) {
        Integer ideaId=persistedIdeaIds.get(idea);
        if(ideaId==null || currentUserId<=0) {
            detailError(idea,"The idea or signed-in helper could not be identified.");
            return;
        }
        try {
            List<Person> candidates=userDAO.findByRole(STUDENT).stream()
                    .filter(account->!idea.author.email.equalsIgnoreCase(account.getEmail()))
                    .filter(account->idea.team.stream().noneMatch(
                            member->member.email.equalsIgnoreCase(account.getEmail())))
                    .map(this::personForUser)
                    .toList();
            if(candidates.isEmpty()) {
                detailError(idea,"There are no eligible students to add.");
                return;
            }

            var student=combo(candidates,null);
            student.setPromptText("Select a student");
            dialog("Add a student to the team",
                    "This student will be added immediately to this assigned idea’s team.",
                    "Add to team",false,field("Student",student),()->{
                        try {
                            Person selectedStudent=student.getValue();
                            if(selectedStudent==null) {
                                throw new SQLException("Select a student to add.");
                            }
                            var account=userDAO.findByEmail(selectedStudent.email);
                            if(account.isEmpty() || !ideaMemberDAO.addMemberByAssignedHelper(
                                    ideaId,account.get().getUserId(),currentUserId)) {
                                throw new SQLException("The student could not be added. Confirm you are assigned to this idea and reload the team.");
                            }
                            idea.team.add(selectedStudent);
                            detail(idea);
                            toast("Student added to the team");
                        } catch(SQLException e) {
                            detailError(idea,"Could not add student: "+e.getMessage());
                        }
                    });
        } catch(SQLException e) {
            detailError(idea,"Could not load eligible students: "+e.getMessage());
        }
    }
    private void removeTeamMember(Idea idea,Person member) {
        dialog("Remove team member?",
                member.name+" will be removed from this idea’s team.",
                "Remove",true,null,()->{
                    try {
                        Integer ideaId=persistedIdeaIds.get(idea);
                        int memberId=userDAO.findByEmail(member.email)
                                .map(User::getUserId)
                                .orElseThrow(()->new SQLException("The member account could not be found."));
                        if(ideaId==null || !ideaMemberDAO.removeMemberByAssignedHelper(
                                ideaId,memberId,currentUserId)) {
                            throw new SQLException("The member could not be removed. Reload the team and try again.");
                        }
                        render();
                        toast("Team member removed");
                    } catch(SQLException e) {
                        detailError(idea,"Could not remove team member: "+e.getMessage());
                    }
                });
    }
    private void detailError(Idea idea,String message) {
        detail(idea);
        var failure=error();
        failure.setText(message);
        content.getChildren().add(0,panel(failure));
    }
    private boolean canViewTeamDiscussion(Idea idea) {
        return user.role==ADMIN
                || idea.author.email.equalsIgnoreCase(user.email)
                || idea.helper!=null && idea.helper.email.equalsIgnoreCase(user.email)
                || idea.team.stream().anyMatch(member->member.email.equalsIgnoreCase(user.email));
    }
    private VBox teamDiscussion(Idea idea,boolean canPost) throws SQLException {
        Integer ideaId=persistedIdeaIds.get(idea);
        if(ideaId==null) {
            throw new SQLException("The idea could not be identified.");
        }

        var discussion=panel(title("Team Discussion"),
                small("Share guidance, ask questions, and post progress updates."));
        if(canPost) {
            var input=new TextArea();
            input.setPromptText("Write an update or question (up to 4,000 characters)");
            input.setWrapText(true);
            input.setPrefRowCount(3);
            var problem=error();
            var post=primary("Post update",()->{
                if(input.getText().isBlank()) {
                    problem.setText("Write a message before posting.");
                    return;
                }
                try {
                    if(currentUserId<=0 || !teamDiscussionDAO.postMessage(
                            ideaId,currentUserId,input.getText())) {
                        throw new SQLException("Your message could not be posted. Check that it is under 4,000 characters.");
                    }
                    detail(idea);
                    toast("Discussion update posted");
                } catch(SQLException e) {
                    problem.setText("Could not post update: "+e.getMessage());
                }
            });
            discussion.getChildren().addAll(input,problem,row(0,space(),post),line());
        } else {
            discussion.getChildren().addAll(small("Read-only for administrators."),line());
        }

        List<TeamDiscussionMessage> messages=teamDiscussionDAO.findByIdeaId(ideaId);
        if(messages.isEmpty()) {
            discussion.getChildren().add(small("No discussion updates yet."));
        }
        for(TeamDiscussionMessage message:messages) {
            String postedAt=date(message.getCreatedAt())+" "
                    +message.getCreatedAt().format(DateTimeFormatter.ofPattern("HH:mm"));
            discussion.getChildren().add(col(6,
                    small(message.getAuthorName()+" · "+role(message.getAuthorRole())+" · "+postedAt),
                    body(message.getMessage())));
        }
        return discussion;
    }
    private boolean canManageTeamPlan(Idea idea) {
        return user.role==STUDENT && idea.author.email.equalsIgnoreCase(user.email)
                || user.role==HELPER && idea.helper!=null
                && idea.helper.email.equalsIgnoreCase(user.email);
    }
    private VBox teamPlan(Idea idea,boolean canManage) throws SQLException {
        Integer ideaId=persistedIdeaIds.get(idea);
        if(ideaId==null) throw new SQLException("The idea could not be identified.");

        var plan=panel(title("Team Plan"),
                small("Track milestones and assigned work. Use Team Discussion for narrative updates."));
        if(canManage) {
            var milestoneTitle=input("Milestone title");
            var milestoneGoal=new TextArea();
            milestoneGoal.setPromptText("Goal or outcome");
            milestoneGoal.setWrapText(true);
            milestoneGoal.setPrefRowCount(2);
            var milestoneDue=new DatePicker();
            var failure=error();
            var create=primary("Add milestone",()->{
                if(milestoneDue.getValue()==null) {
                    failure.setText("Choose a due date for this milestone.");
                    return;
                }
                try {
                    if(currentUserId<=0 || !teamPlanDAO.createMilestone(ideaId,currentUserId,
                            milestoneTitle.getText(),milestoneGoal.getText(),milestoneDue.getValue())) {
                        throw new SQLException("The milestone could not be saved. Check the title and goal.");
                    }
                    detail(idea);
                    toast("Milestone added");
                } catch(SQLException e) {
                    failure.setText("Could not save milestone: "+e.getMessage());
                }
            });
            plan.getChildren().addAll(
                    label("Add a milestone",14,INK,true),
                    field("Title",milestoneTitle),
                    field("Goal",milestoneGoal),
                    field("Due date",milestoneDue),
                    failure,
                    row(0,space(),create),
                    line());
        }

        List<Person> participants=new ArrayList<>(idea.team);
        if(idea.helper!=null && !participants.contains(idea.helper)) participants.add(idea.helper);
        participants.sort(PERSON_NAME_ORDER);
        List<TeamMilestone> milestones=teamPlanDAO.findMilestonesByIdeaId(ideaId);
        if(milestones.isEmpty()) {
            plan.getChildren().add(small("No milestones have been added yet."));
        }
        DateTimeFormatter dueFormat=DateTimeFormatter.ofPattern("MMM d, yyyy",Locale.ENGLISH);
        for(TeamMilestone milestone:milestones) {
            var milestoneCard=col(10,
                    row(10,wrappedTitle(milestone.title()),space(),
                            small("Due "+milestone.dueDate().format(dueFormat))),
                    body(milestone.goal()),
                    small("Status: "+milestone.status()));
            milestoneCard.setPadding(new Insets(14));
            milestoneCard.setStyle("-fx-background-color:#f6f9f8;-fx-background-radius:10;");

            if(canManage) {
                var milestoneStatus=combo(List.of("PLANNED","IN_PROGRESS","DONE"),milestone.status());
                var updateMilestone=button("Update status","link","",()->{
                    try {
                        if(!teamPlanDAO.updateMilestoneStatus(ideaId,milestone.milestoneId(),
                                currentUserId,milestoneStatus.getValue())) {
                            throw new SQLException("The milestone status could not be updated.");
                        }
                        detail(idea);
                    } catch(SQLException e) {
                        detailError(idea,"Could not update milestone: "+e.getMessage());
                    }
                });
                milestoneCard.getChildren().add(row(8,small("Milestone progress"),
                        milestoneStatus,updateMilestone));
            }

            List<TeamActionItem> items=teamPlanDAO.findActionItemsByMilestoneId(
                    milestone.milestoneId());
            if(items.isEmpty()) milestoneCard.getChildren().add(small("No action items yet."));
            for(TeamActionItem item:items) {
                milestoneCard.getChildren().addAll(line(),
                        label(item.title(),14,INK,true),
                        small(item.ownerName()+" · Due "+item.dueDate().format(dueFormat)
                                +" · "+item.status()));
                if(!item.details().isBlank()) milestoneCard.getChildren().add(body(item.details()));
                if(currentUserId==item.ownerUserId() || canManage) {
                    var itemStatus=combo(List.of("TODO","IN_PROGRESS","DONE"),item.status());
                    var updateItem=button("Save progress","link","",()->{
                        try {
                            if(!teamPlanDAO.updateActionItemStatus(item.actionItemId(),
                                    currentUserId,itemStatus.getValue())) {
                                throw new SQLException("You may update an item only if you own it or manage this team.");
                            }
                            detail(idea);
                        } catch(SQLException e) {
                            detailError(idea,"Could not update action item: "+e.getMessage());
                        }
                    });
                    milestoneCard.getChildren().add(row(8,small("Progress"),
                            itemStatus,updateItem));
                }
            }

            if(canManage) {
                var itemTitle=input("Action item title");
                var itemDetails=new TextArea();
                itemDetails.setPromptText("Details (optional)");
                itemDetails.setWrapText(true);
                itemDetails.setPrefRowCount(2);
                var owner=combo(participants,null);
                owner.setPromptText("Choose a participant");
                var itemDue=new DatePicker();
                var itemFailure=error();
                var createItem=primary("Add action item",()->{
                    if(owner.getValue()==null || itemDue.getValue()==null) {
                        itemFailure.setText("Choose an owner and due date for this action item.");
                        return;
                    }
                    try {
                        var storedOwner=userDAO.findByEmail(owner.getValue().email);
                        if(currentUserId<=0 || storedOwner.isEmpty()
                                || !teamPlanDAO.createActionItem(ideaId,milestone.milestoneId(),
                                currentUserId,storedOwner.get().getUserId(),itemTitle.getText(),
                                itemDetails.getText(),itemDue.getValue())) {
                            throw new SQLException("The action item could not be saved. Confirm its owner is on this team.");
                        }
                        detail(idea);
                        toast("Action item added");
                    } catch(SQLException e) {
                        itemFailure.setText("Could not save action item: "+e.getMessage());
                    }
                });
                milestoneCard.getChildren().addAll(
                        label("Add an action item",14,INK,true),
                        field("Title",itemTitle),
                        field("Details",itemDetails),
                        field("Owner",owner),
                        field("Due date",itemDue),
                        itemFailure,
                        row(0,space(),createItem));
            }
            plan.getChildren().add(milestoneCard);
        }
        return plan;
    }
    void detail(Idea i) {
        if(!i.canRead(user)) throw new IllegalArgumentException();
        shell(user.role==ADMIN?"Idea Review":"Idea Details");
        var top=row(14,button("Back to "+page,"link","back",this::render),space());
        Integer detailIdeaId=persistedIdeaIds.get(i);
        if(user.role==STUDENT && !i.team.contains(user)) {
            try {
                TeamJoinRequest.Status requestStatus=detailIdeaId==null
                        ? null
                        : teamJoinRequestDAO.findStatus(detailIdeaId,currentUserId).orElse(null);
                if(requestStatus==TeamJoinRequest.Status.PENDING) {
                    top.getChildren().add(small("Request pending"));
                } else {
                    top.getChildren().add(primary("Request to join",()->join(i)));
                }
            } catch(SQLException e) {
                var failure=error();
                failure.setText("Could not check your join request: "+e.getMessage());
                top.getChildren().add(failure);
            }
        }
        var description=panel(row(14,symbol(i),grow(wrappedTitle(i.title)),badge(i.status)),
            body(i.category+"   •   Submitted by "+i.author+"   •   "+date(i.history.get(0).time())),line(),body(i.description));
        var left=col(20,description);
        left.setAlignment(Pos.TOP_LEFT);
        var history=panel(title("Status History"));
        for(Event e:i.history){
            var dot=tile(tile(new Region(),GREEN,9,9),"#daf1ec",19,19);
            history.getChildren().add(row(12,dot,col(5,label(e.text(),14,INK,true),small(stamp(e)))));
        }
        boolean canManageTeam=user.role==HELPER && i.helper!=null
                && i.helper.email.equalsIgnoreCase(user.email);
        var team=panel(row(10,title("Team Members ("+i.team.size()+")"),space(),
                canManageTeam?primary("Add student",()->addStudentToTeam(i)):new Region()));
        for(Person p:i.team) {
            var memberRow=row(10,avatar(p,32),grow(label(p.name,14,INK,true)),
                    small(i.author.email.equalsIgnoreCase(p.email)?"Submitter":"Member"));
            if(canManageTeam && p.role==STUDENT
                    && !i.author.email.equalsIgnoreCase(p.email)) {
                memberRow.getChildren().add(button("Remove","link","",
                        ()->removeTeamMember(i,p)));
            }
            team.getChildren().add(memberRow);
        }
        if(i.author.email.equalsIgnoreCase(user.email)) {
            try {
                if(detailIdeaId==null) throw new SQLException("The idea could not be identified.");
                List<TeamJoinRequest> requests=teamJoinRequestDAO.findPendingByIdeaId(detailIdeaId);
                if(!requests.isEmpty()) {
                    var pending=panel(title("Join Requests ("+requests.size()+")"));
                    for(TeamJoinRequest request:requests) {
                        var actions=row(8,
                                primary("Approve request",()->decideJoinRequest(i,request,true)),
                                button("Decline","link","",()->decideJoinRequest(i,request,false)));
                        pending.getChildren().addAll(
                                row(10,avatar(new Person(request.getFullName(),request.getEmail(),"",STUDENT),32),
                                        grow(col(3,label(request.getFullName(),14,INK,true),small(request.getEmail())))),
                                actions);
                    }
                    left.getChildren().add(pending);
                }
            } catch(SQLException e) {
                var failure=error();
                failure.setText("Could not load team join requests: "+e.getMessage());
                left.getChildren().add(panel(failure));
            }
        }
        var right=width(col(20,history,team),355);
        right.setAlignment(Pos.TOP_LEFT);
        if(user.role==ADMIN) {
            List<Person> helperOptions;
            try {
                helperOptions=loadHelpers();
            } catch(SQLException e) {
                var failure=error();
                failure.setText("Could not load helper accounts: "+e.getMessage());
                right.getChildren().add(panel(failure));
                helperOptions=List.of();
            }
            var helpers=combo(helperOptions,i.helper);
            helpers.setPromptText("Select a helper");
            helpers.setMinWidth(90);
            var assign=primary("Assign",()->{
                try {
                    Person helper=helpers.getValue();
                    Integer ideaId=persistedIdeaIds.get(i);
                    if(ideaId==null) {
                        throw new SQLException("The idea could not be identified. Reload it and try again.");
                    }
                    var storedHelper=userDAO.findByEmail(helper.email);
                    if(storedHelper.isEmpty() || storedHelper.get().getRole()!=HELPER) {
                        throw new SQLException("The selected helper does not have a saved helper account.");
                    }
                    if(!ideaDAO.updateHelperId(ideaId,storedHelper.get().getUserId())) {
                        throw new SQLException("The helper assignment could not be saved.");
                    }
                    i.assign(user,helper);
                    detail(i);
                    toast("Helper assigned");
                } catch(SQLException | IllegalArgumentException e) {
                    detailError(i,"Could not assign helper: "+e.getMessage());
                }
            });
            assign.disableProperty().bind(helpers.valueProperty().isNull().or(helpers.valueProperty().isEqualTo(i.helper)));
            right.getChildren().add(0,panel(title("Assigned Helper"),row(8,grow(helpers),assign)));
        } else if(i.canReadFeedback(user)) {
            team.getChildren().addAll(line(),label("Assigned helper",14,INK,true),body(i.helper==null?"Not yet assigned":i.helper.name));
        }
        if(i.canReadFeedback(user)) {
            var comments=panel(title("Admin Feedback"));
            if(user.role==ADMIN) {
                var note=new TextArea();
                note.setPromptText("Feedback for the team and assigned helper");
                note.setWrapText(true);
                note.setPrefRowCount(3);
                var err=error();
                note.textProperty().addListener((o,a,b)->err.setText(""));
                var actions=row(10,button("Post comment","","",()->{
                    if(note.getText().isBlank()){err.setText("Enter a comment to post.");return;}
                    try {
                        Integer ideaId=persistedIdeaIds.get(i);
                        if(ideaId==null || currentUserId<=0) {
                            throw new SQLException("The idea or signed-in admin could not be identified.");
                        }
                        if(!commentDAO.saveComment(new model.Comment(ideaId,currentUserId,note.getText().strip()))) {
                            throw new SQLException("The comment could not be saved.");
                        }
                        i.comment(user,note.getText(),LocalDateTime.now());
                        db.log(i,"Admin left feedback on ","chat",null,LocalDateTime.now());
                        detail(i);
                        toast("Comment posted");
                    } catch(SQLException e) {
                        err.setText("Could not save comment: "+e.getMessage());
                    }
                }),space());
                Consumer<Status> decide=next->{
                    var reason=note.getText().strip();
                    if(next==REJECTED && reason.isEmpty()){err.setText("Explain the rejection in the feedback field first.");return;}
                    String verb=next==APPROVED?"Approve":next==REJECTED?"Reject":"Start review";
                    dialog(verb+"?","“"+i.title+"” will move to "+next+"."+(next!=UNDER_REVIEW?" This decision is final.":"")+
                        (reason.isEmpty()?"":" Your feedback will be shared with the team and helper."),verb,next==REJECTED,null,()->{
                            try {
                                Integer ideaId=persistedIdeaIds.get(i);
                                if(ideaId==null || currentUserId<=0) {
                                    throw new SQLException("The idea or signed-in admin could not be identified.");
                                }
                                if(!reviewDAO.recordStatusChange(ideaId,
                                        model.IdeaStatus.valueOf(i.status.name()),
                                        model.IdeaStatus.valueOf(next.name()),currentUserId,reason)) {
                                    throw new SQLException("The review could not be saved; reload the idea and try again.");
                                }
                                LocalDateTime changedAt=LocalDateTime.now();
                                i.change(user,next,reason,changedAt);
                                db.log(i,next+"  •  ","check",null,changedAt);
                                detail(i);
                                toast("Status updated to "+next);
                            } catch(SQLException e) {
                                err.setText("Could not save review: "+e.getMessage());
                            }
                        });
                };
                if(i.status==SUBMITTED) actions.getChildren().add(primary("Start review",()->decide.accept(UNDER_REVIEW)));
                if(i.status==UNDER_REVIEW) actions.getChildren().addAll(button("Reject","danger","",()->decide.accept(REJECTED)),primary("Approve",()->decide.accept(APPROVED)));
                comments.getChildren().addAll(note,err,actions,line());
            }
            if(i.feedback.isEmpty()) comments.getChildren().add(small("No feedback yet."));
            for(Event e:i.feedback) comments.getChildren().add(col(7,small(stamp(e)),body(e.text())));
            left.getChildren().add(comments);
        }
        if(canViewTeamDiscussion(i)) {
            try {
                left.getChildren().add(teamPlan(i,canManageTeamPlan(i)));
            } catch(SQLException e) {
                var failure=error();
                failure.setText("Could not load team plan: "+e.getMessage());
                left.getChildren().add(panel(title("Team Plan"),failure));
            }
            try {
                boolean canPost=user.role==STUDENT || user.role==HELPER;
                left.getChildren().add(teamDiscussion(i,canPost));
            } catch(SQLException e) {
                var failure=error();
                failure.setText("Could not load team discussion: "+e.getMessage());
                left.getChildren().add(panel(title("Team Discussion"),failure));
            }
        }
        left.setMinWidth(0);
        left.setPrefWidth(1);
        right.setMaxWidth(MAX);
        var layout=columns(left,right,64,930);
        layout.setAlignment(Pos.TOP_LEFT);
        content.getChildren().addAll(top,layout);
    }
    boolean validCategory(String c) {
        return !c.isBlank() && c.length()<=50 && !List.of("other","all categories").contains(c.toLowerCase(Locale.ROOT));
    }
    void manage() {
        if(user.role!=ADMIN) throw new IllegalArgumentException();
        if(page.equals(CATS)){
            List<Category> categories;
            List<Idea> ideas;
            try {
                categories=categoryDAO.getAllCategories();
                ideas=loadPersistedIdeas(ALL);
            } catch(SQLException e) {
                var failure=error();
                failure.setText("Could not load categories: "+e.getMessage());
                content.getChildren().add(panel(failure));
                return;
            }
            var add=input("New category name");
            var err=error();
            var list=panel(row(12,grow(add),primary("Add category",()->saveCategory(null,add.getText().strip(),err))),err,line());
            for(Category category:categories){
                String nameText=category.getCategoryName();
                var name=input("");
                name.setText(nameText);
                var problem=error();
                long n=ideas.stream().filter(i->i.category.equals(nameText)).count();
                var save=button("Save","","",()->saveCategory(category,name.getText().strip(),problem));
                save.disableProperty().bind(name.textProperty().isEqualTo(nameText));
                list.getChildren().addAll(row(18,grow(name),width(small(n+(n==1?" idea":" ideas")),92),save),problem);
            }
            content.getChildren().add(list);
        } else {
            var list=panel(title("User roles"),body("Staff access is assigned here. Existing team members, assigned helpers and the signed-in admin keep their roles."),line());
            List<User> accounts;
            try {
                loadPersistedIdeas(ALL);
                accounts=userDAO.findAll();
            } catch(SQLException e) {
                var failure=error();
                failure.setText("Could not load users: "+e.getMessage());
                content.getChildren().add(panel(failure));
                return;
            }
            if(accounts.isEmpty()) list.getChildren().add(empty("No user accounts found."));
            for(User account:accounts){
                Person person=personForUser(account);
                var role=combo(List.of(Role.values()),person.role);
                var problem=error();
                var save=button("Save role","","",()->{
                    Role nextRole=role.getValue();
                    dialog("Change user role?",person.name+" will have "+role(nextRole)+" permissions at next sign-in.","Change role",false,null,
                            ()->saveUserRole(person,nextRole,problem));
                });
                role.setDisable(roleIsLocked(person));
                save.disableProperty().bind(role.valueProperty().isEqualTo(person.role));
                list.getChildren().addAll(row(14,avatar(person,36),grow(label(person.name,15,INK,true)),
                        grow(small(person.email)),width(role,150),save),problem);
            }
            content.getChildren().add(list);
        }
    }
    private boolean roleIsLocked(Person person) {
        if(isSuperAdmin(person)) return true;
        if(person==user) return true;
        if(isSuperAdmin(user)) return false;
        return db.ideas.stream().anyMatch(i->i.helper==person||i.team.contains(person));
    }
    private boolean isSuperAdminEmail(String email) {
        return email!=null && email.equalsIgnoreCase(SUPER_ADMIN_EMAIL);
    }
    private boolean isSuperAdmin(Person person) {
        return person!=null && isSuperAdminEmail(person.email);
    }
    private User enforceSuperAdminRole(User account) throws SQLException {
        if(account==null || !isSuperAdminEmail(account.getEmail())) return account;
        if(account.getRole()!=ADMIN) {
            if(!userDAO.updateRole(account.getUserId(),ADMIN)) {
                throw new SQLException("The super-admin role could not be saved.");
            }
            return userDAO.findById(account.getUserId()).orElseThrow(
                    ()->new SQLException("The super-admin account could not be reloaded."));
        }
        return account;
    }
    private void promoteExistingSuperAdmin() throws SQLException {
        var account=userDAO.findByEmail(SUPER_ADMIN_EMAIL);
        if(account.isPresent()) enforceSuperAdminRole(account.get());
    }
    void saveUserRole(Person person,Role nextRole,Label err) {
        if(nextRole==null || roleIsLocked(person)) {
            err.setText("This user's role cannot be changed while they are signed in, assigned, or on a team.");
            return;
        }
        try {
            var account=userDAO.findByEmail(person.email);
            if(account.isEmpty()) {
                throw new SQLException("The user account could not be found.");
            }
            if(!userDAO.updateRole(account.get().getUserId(),nextRole)) {
                throw new SQLException("The user role could not be saved.");
            }
            person.role=nextRole;
            render();
            toast("User role updated");
        } catch(SQLException e) {
            err.setText("Could not save user role: "+e.getMessage());
        }
    }
    void saveCategory(Category oldCategory,String name,Label err) {
        if(!validCategory(name)) {
            err.setText("Use a unique, specific category name of 1–50 characters.");
            return;
        }
        try {
            List<Category> categories=categoryDAO.getAllCategories();
            boolean duplicate=categories.stream().anyMatch(category->
                    (oldCategory==null || category.getCategoryId()!=oldCategory.getCategoryId())
                            && category.getCategoryName().equalsIgnoreCase(name));
            if(duplicate) {
                err.setText("Use a unique, specific category name of 1–50 characters.");
                return;
            }
            Category updated=oldCategory==null
                    ? new Category(name)
                    : new Category(oldCategory.getCategoryId(),name);
            boolean saved=oldCategory==null
                    ? categoryDAO.saveCategory(updated)
                    : categoryDAO.updateCategory(updated);
            if(!saved) {
                throw new SQLException("The category could not be saved.");
            }
            if(oldCategory==null) {
                db.categories.add(name);
            } else {
                String oldName=oldCategory.getCategoryName();
                int index=db.categories.indexOf(oldName);
                if(index>=0) db.categories.set(index,name);
                else db.categories.add(name);
                db.ideas.stream().filter(idea->idea.category.equals(oldName)).forEach(idea->idea.category=name);
            }
            render();
            toast("Category saved");
        } catch(SQLException e) {
            err.setText("Could not save category: "+e.getMessage());
        }
    }
}
