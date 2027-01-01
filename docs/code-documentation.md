# Student Innovation Idea Portal — Code Documentation

This guide describes the code and how its main parts work together. The project is a Java desktop app for students to submit ideas, build teams, and follow an admin review process.

**GitHub repository:** [Gebre-Git/Student-Innovation-Idea-portal-](https://github.com/Gebre-Git/Student-Innovation-Idea-portal-)

## What the application does

The portal has three roles:

- **Students** create and browse ideas, request to join teams, and follow their submissions.
- **Helpers** view ideas assigned to them and help coordinate the team.
- **Admins** manage users/categories, assign helpers, review ideas, and leave official feedback.

Ideas move through `SUBMITTED → UNDER_REVIEW → APPROVED` or `REJECTED`. Teams can use a separate discussion thread, milestones, and action items. Status changes and their history are stored in the database.

## How the code is organized

The source is under `src/` (rather than Maven's default `src/main/java` layout).

| Package/file | What it is responsible for |
|---|---|
| `Main.java` | Starts the JavaFX application. |
| `gui.PortalApp` | Builds the screens and coordinates login, submissions, browsing, reviews, teams, and navigation. It calls DAO classes when data needs to be loaded or saved. |
| `gui.Workspace` | Holds GUI-side state and sample/demo data, including nested `Person`, `Idea`, `Status`, and activity types. This is not the SQLite database. |
| `gui.WindowFrame` | Creates the application window and handles window controls/resizing. |
| `gui.Art` | Provides UI icons and visual helpers. |
| `model` | Holds the persistent Java data types used by the data-access code. |
| `dao` | Contains the SQL/JDBC operations, grouped by the kind of data or workflow. |
| `database.DatabaseConnection` | Opens SQLite connections, enables foreign keys, and initializes the schema. |
| `security.PasswordHasher` | Creates and verifies salted password hashes. |
| `database/schema.sql` | Creates database tables, constraints, and the initial categories. |

`PortalApp` currently coordinates workflows and calls DAOs directly; there is no separate service package. The GUI's `Workspace` types are also distinct from the persistent classes under `model`.

## Main classes

### GUI and application startup

- **`Main`** calls `Application.launch(PortalApp.class, args)`.
- **`PortalApp`** extends JavaFX `Application`. Its `start(Stage)` method initializes the database and displays the sign-in flow. The class creates JavaFX controls and routes user actions to the relevant DAO.
- **`Workspace`** contains GUI-oriented objects and in-memory example content. When database rows are loaded, `PortalApp` maps them into this representation for displaying screens.
- **`WindowFrame`** and **`Art`** support the desktop window and visual assets.

### Model classes

- **`User`**, **`Role`** — account details and the `STUDENT`, `HELPER`, or `ADMIN` role.
- **`Idea`**, **`IdeaStatus`** — idea details and the review lifecycle states.
- **`Category`** — idea category.
- **`Comment`** — official admin feedback.
- **`StatusHistory`** — previous/current status, actor, and change time.
- **`TeamMember`** — a user's membership in an idea team.
- **`TeamJoinRequest`** — a student's request to join, including its status.
- **`TeamDiscussionMessage`** — an attributed team message.
- **`TeamMilestone`** and **`TeamActionItem`** — planning records, represented as Java records.

### Data-access objects

A DAO (Data Access Object) groups database operations and keeps SQL out of most UI event handlers.

- **`UserDAO`** — creates and finds accounts, lists users, and updates account/profile data.
- **`CategoryDAO`** — lists and manages categories.
- **`IdeaDAO`** — creates, finds, lists, and updates ideas.
- **`IdeaMemberDAO`** — lists and changes team membership.
- **`TeamJoinRequestDAO`** — creates requests and processes creator approval/rejection.
- **`ReviewDAO`** — validates and saves review status transitions.
- **`CommentDAO`** — saves and loads official comments.
- **`StatusHistoryDAO`** — records and loads status history.
- **`TeamDiscussionDAO`** — saves and loads discussion messages.
- **`TeamPlanDAO`** — creates and updates milestones and action items.

## How a request reaches the database

The general path is:

```text
JavaFX control → PortalApp workflow → model values / DAO → JDBC
               → DatabaseConnection → SQLite
               → DAO result → PortalApp → updated JavaFX screen
```

For example, on idea submission, the JavaFX form reads and validates the title, description, and category. `PortalApp` creates a `model.Idea` and calls `IdeaDAO`. The DAO uses JDBC prepared statements to save it. SQLite applies schema constraints and timestamps. The result is returned to `PortalApp`, which displays the newly submitted idea.

For login, `PortalApp` uses `UserDAO.findByEmail(...)`, then `PasswordHasher.verify(...)` checks the entered password against the stored hash. The user's stored role determines which screens and actions are available.

## Database

The application uses SQLite through JDBC. `DatabaseConnection.initialize()` reads `database/schema.sql` when the app starts. Each connection enables SQLite foreign-key enforcement.

The schema defines ten tables:

1. `users`
2. `categories`
3. `ideas`
4. `idea_members`
5. `team_join_requests`
6. `comments`
7. `team_discussion_messages`
8. `team_milestones`
9. `team_action_items`
10. `status_history`

Prepared statements are used for query values. SQL constraints enforce structural rules such as allowed roles/statuses and valid references. Application/DAO checks enforce additional workflow rules, including who may review an idea or manage its team.

## Ordering of lists

List order is specified in the database queries instead of relying on SQLite's unspecified natural row order:

- Categories are alphabetical, without case affecting order.
- User names are alphabetical, without case affecting order; user ID resolves duplicate names.
- Ideas are newest first; idea ID resolves matching timestamps.
- The admin review queue is oldest first, so pending work is considered in submission order. The dashboard and full queue use the same order.
- Team join requests are oldest first.
- Discussion messages and status history are chronological, with IDs as tie-breakers.
- Comments are loaded in creation order; the idea details view reverses them so latest feedback is convenient to access.
- Milestones and action items are ordered by earliest due date.
- Membership records are retrieved by join time; displayed team names and action-item owner choices are alphabetical.

The full review queue was adjusted to match the dashboard's “Oldest first” label. These orders are now noted next to the relevant query/reversal in the code.

### Presentation feedback: what we inferred

The exact instructor comment was not provided in writing. Based on the group's note that it concerned list ordering, a reasonable interpretation is: **“Make the order of each list clear and consistent, and make the review queue process older submissions first.”** This is an anticipated paraphrase, not a quotation attributed to the instructor.

The code already specified meaningful order for most lists. The full admin queue was the inconsistency: its dashboard preview was oldest-first, while its full list inherited newest-first ordering. The full list now reverses the filtered queue to match the dashboard. If the instructor specified a different order during the presentation, use that exact direction when revising the list.

## Security overview

- **`PasswordHasher`** uses PBKDF2-HMAC-SHA256 with a random salt. The database stores the hash information, not a plain-text password.
- On login, the entered password is hashed using the stored salt/settings and compared with the stored derived value.
- DAO queries use prepared statements for user-supplied values.
- Role-sensitive operations check the actor and their relationship to the idea/team.
- Foreign keys are enabled for each SQLite connection.

## Build, run, and checks

The project uses Maven. The `pom.xml` targets Java 17 and defines JavaFX and SQLite JDBC dependencies.

Run these commands from the repository root:

```text
mvn test
mvn javafx:run
```

The Maven test phase runs executable check classes for review, status history, users, team management, team discussion, team planning, and GUI/window behavior. These are Java check programs configured in Maven; they are not JUnit tests.

## Notes about current implementation

- `PortalApp` is the main workflow coordinator and is large; it calls DAOs directly.
- Persistent data types in `model` and GUI display/state types in `Workspace` are separate representations.
- Team planning is represented in the schema, models, DAO, and checks. Confirm the current screen/demo build before promising a particular interaction.
- The submission path writes the idea and initial status-history entry to SQLite. The GUI adds the creator to its in-memory workspace team, but the inspected submission path does not save that creator to `idea_members`. Avoid claiming this membership is persisted unless that behavior has been verified or fixed.
- Future improvements documented by the project include suggested helper assignment, multiple helpers per idea, and a separate service layer to better isolate business workflows.
