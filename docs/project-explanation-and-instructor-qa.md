# Student Innovation Idea Portal
## Project Explanation, Class Guide, OOP Concepts, and Instructor Q&A

This is a teammate reference for understanding and explaining the current project. It is based on the Java source, Maven configuration, schema, and test/check classes in the repository. It describes the implementation as it is; it is not a claim that every feature uses one unified architecture or is production-ready.

## 1. Project overview

The Student Innovation Idea Portal is a desktop application for SIT students to submit innovation ideas, discover projects, and coordinate teams. It provides a shared process for ideas that might otherwise be exchanged informally and then lose visibility or follow-up.

Each idea is associated with a submitter, category, status, and potentially a helper and team. Administrators review ideas and record decisions. Students can browse and request to join teams. Helpers support assigned ideas and their participants. The application also provides comments, team discussion, status history, milestones, and action items.

### The problem

Informal idea sharing does not reliably provide:

- A permanent, searchable record of an idea.
- A known stage in the review process.
- Clear responsibility for reviewing or supporting it.
- A way to assemble and coordinate a team.
- A history of decisions and feedback.

### The solution

The portal combines:

1. A JavaFX desktop interface with role-specific screens.
2. Role-aware workflows for students, helpers, and admins.
3. SQLite persistence accessed through JDBC and DAOs.
4. A defined status lifecycle and records of review activity.
5. Team features for membership, discussion, and planning.

The project is built for a college OOP course. It demonstrates a practical application of classes, objects, packages, enums, collections, exception handling, inheritance through JavaFX, and database/GUI technologies beyond the basics.

## 2. Roles and functional behavior

### Student

- Creates an account and signs in.
- Submits an idea with a title, description, and category.
- Browses ideas and filters by category, status, or keyword.
- Requests to join another student's idea.
- Sees their own submissions and team memberships.
- Participates in team discussion and planning when eligible.

The idea creator is initially included as a team member. A student requesting to join must wait for the creator to approve or reject the request; duplicate team membership is prevented.

### Helper

- Sees ideas assigned to them.
- Supports assigned teams.
- Can coordinate eligible student membership according to the implemented rules.
- Can participate in team discussion and manage team planning for an assigned idea.

Helpers do not conduct official reviews or manage accounts.

### Admin

- Browses and reviews ideas.
- Assigns one helper to an idea.
- Changes a submission's review status according to the permitted lifecycle.
- Records official feedback and approval/rejection decisions.
- Manages users and categories.
- Sees an overview of idea counts and recent submissions.

The application treats the configured super-admin specially; the exact account should be confirmed with the team and must not be guessed from this document.

## 3. Idea lifecycle and data rules

The primary workflow is:

```text
SUBMITTED → UNDER_REVIEW → APPROVED
                         → REJECTED
```

- A new idea starts as `SUBMITTED`.
- An admin moves it to `UNDER_REVIEW`.
- From review, an admin records `APPROVED` or `REJECTED`.
- Rejection requires a comment explaining the decision.
- Approved and rejected ideas are final in version 1.
- Successful status changes are stored in status history.

Role and lifecycle rules are checked in application/data-access operations, not only in the JavaFX screen. SQL constraints additionally restrict valid role/status values and enforce relationships. Not every business rule is expressible in the database, so both layers matter.

## 4. Architecture: how a request moves through the system

The project has these main packages:

```text
Main
  └── gui.PortalApp (JavaFX application)
        ├── model objects / GUI presentation objects
        ├── dao classes (SQL operations)
        ├── database.DatabaseConnection
        └── security.PasswordHasher
              └── SQLite database (database/schema.sql)
```

### Startup

1. `Main.main` calls JavaFX's `Application.launch` for `PortalApp`.
2. JavaFX creates `PortalApp` and calls its overridden `start(Stage)` method.
3. `PortalApp` builds the window and loads the stylesheet.
4. It calls `DatabaseConnection.initialize()`, which reads `database/schema.sql`, creates missing tables, and ensures selected user columns exist.
5. The user is shown the sign-in flow.

### Example: student submits an idea

1. The student fills out a JavaFX form.
2. The UI validates required values and resolves the category.
3. `PortalApp` coordinates the workflow and constructs/passes the required data.
4. `IdeaDAO` uses a JDBC prepared statement to write the idea to SQLite.
5. `IdeaMemberDAO` records the creator's team membership.
6. The interface refreshes its current view using DAO queries and/or its GUI workspace representation.

### Example: admin reviews an idea

1. The admin opens the review queue or an idea detail.
2. The interface offers only actions appropriate to the current status.
3. `PortalApp` coordinates the requested transition.
4. `ReviewDAO` records a valid status transition; `CommentDAO` stores official feedback when supplied; `StatusHistoryDAO` retrieves/records the status history.
5. The UI reloads the affected idea and displays the updated status and history.

### Important architecture nuance: two kinds of idea/user representation

The source contains persistent model classes in `model` (for example `model.Idea` and `model.User`) and also GUI-side types nested in `gui.Workspace` (including `Workspace.Idea`, `Workspace.Person`, and `Workspace.Status`). `PortalApp` bridges database/DAO results into the representation it uses to build screens; it also has an in-memory workspace with fictional sample records.

This means the project is not a perfectly separated, single-model MVC/service architecture. The persistent record types and GUI-facing data structures serve different purposes, and `PortalApp` is a substantial coordinator that calls DAOs directly. There is no separate service package. Be straightforward about this if asked: it is a current design tradeoff and a possible refactoring opportunity, not a feature to conceal.

## 5. Main class and package breakdown

### Entry point and interface

| Class | Purpose and explanation |
|---|---|
| `Main` | Small entry point. Its `main` method launches JavaFX with `PortalApp`. |
| `gui.PortalApp` | Main JavaFX application and workflow coordinator. Builds sign-in, dashboards, forms, lists, and detail views; routes actions to DAOs; handles role-aware screen behavior; keeps UI state. It extends `Application` and overrides `start`. |
| `gui.Workspace` | Package-private GUI-side workspace/state model. Contains UI-oriented nested types such as `Person`, `Idea`, `Event`, and `Activity`, plus collections and fictional sample data. It is not the SQLite database. |
| `gui.WindowFrame` | Creates the application window frame and implements window controls, resizing, maximize/minimize, and close behavior. |
| `gui.Art` | UI helper for icons/visual assets. |

### Persistent domain model (`model`)

These classes represent records and concepts the DAOs read from or write to SQLite. Most use private fields, constructors, accessors, and validation methods; some newer team planning types are Java records.

| Class/type | Responsibility |
|---|---|
| `User` | Account identity, name, email, password hash, role, profile fields, and creation time; includes validity checks. |
| `Role` | Enum of `STUDENT`, `ADMIN`, and `HELPER`. |
| `Idea` | Idea ID, title, description, category, submitter, helper/reviewer IDs, status, and timestamps; includes validity checks. |
| `IdeaStatus` | Enum of the four lifecycle states. |
| `Category` | Category ID/name and validity checks. |
| `Comment` | Official admin feedback associated with an idea and timestamp. |
| `StatusHistory` | Old/new status, idea, optional admin ID, and change time. |
| `TeamMember` | Idea/user membership, team role, and join time. |
| `TeamJoinRequest` | A request from a student to join an idea, requester details, state, and timestamps; it also defines request statuses. |
| `TeamDiscussionMessage` | Discussion text and author/idea information, including display information such as author name/role. |
| `TeamMilestone` | Record for an idea milestone: title, goal, due date, and status. Implemented as a Java record. |
| `TeamActionItem` | Record for a milestone task: title/details, owner, due date, and status. Implemented as a Java record. |

### Data access (`dao`)

DAO means **Data Access Object**. Each DAO groups database operations for a particular kind of record or workflow. It accepts values, runs parameterized SQL using JDBC, and returns model objects, collections, optionals, or success results. The GUI does not need to embed each SQL query in every button handler.

| DAO | Main responsibility |
|---|---|
| `UserDAO` | Save/find users; list users by ID or role; update roles/profile data. |
| `CategoryDAO` | List, find, save, and update categories. |
| `IdeaDAO` | Save/find/list ideas; list by submitter/category; update idea details and helper assignment. |
| `IdeaMemberDAO` | Add/list/remove members and apply helper-specific team membership operations. |
| `TeamJoinRequestDAO` | Create/find join requests and approve/reject requests under the creator decision workflow. |
| `ReviewDAO` | Record permitted status transitions and review decisions. |
| `CommentDAO` | Save and retrieve official admin comments for an idea. |
| `StatusHistoryDAO` | Record/query status-history entries. |
| `TeamDiscussionDAO` | Post and retrieve discussion messages. |
| `TeamPlanDAO` | Create/list/update milestones and action items with actor/idea eligibility checks. |

### Database and password security

| Class/file | Responsibility |
|---|---|
| `database.DatabaseConnection` | Opens SQLite JDBC connections, turns on foreign-key enforcement, reads and runs the schema during initialization, and adds selected missing user columns for compatibility. |
| `database/schema.sql` | Creates tables and database constraints; inserts the predefined categories. Includes users, categories, ideas, membership, join requests, comments, discussion messages, milestones, action items, and status history. |
| `security.PasswordHasher` | Generates salted PBKDF2-HMAC-SHA256 password hashes and verifies supplied passwords against encoded hashes. Uses a random salt and constant-time digest comparison. |

### Supporting/demo class

`demo.CommentDemo` is a small support/demo class, not the main application entry point. The application starts through `Main`.

## 6. Main OOP concepts, with honest project examples

### 6.1 Classes, objects, fields, and methods

A class defines the structure and behavior of a kind of object. An object is a particular instance.

Examples:

- `new Idea(...)` represents one idea.
- `User` represents an account.
- DAO objects such as `new IdeaDAO()` expose methods for idea persistence.
- Methods such as `isValid()`, `saveIdea(...)`, and `findById(...)` keep behavior associated with a suitable class.

In the presentation, explain that an `Idea` object holds the information needed to represent an idea, while `IdeaDAO` knows how to store or retrieve it.

### 6.2 Encapsulation

Encapsulation groups state with a class and controls how it is accessed.

Clear examples in the persistent model package:

- `model.User` and `model.Idea` declare fields `private`.
- Their constructors establish the object values.
- Public getter methods expose selected values.
- `isValid()` centralizes basic validity checks.
- `PasswordHasher` is `final`, has a private constructor, and exposes static hash/verify operations rather than allowing arbitrary instances.

Be precise: encapsulation is not equally strict everywhere. Some GUI-side `Workspace` fields are package-visible/mutable because the UI uses them as in-memory view state. This is a useful distinction if the instructor asks for critique.

### 6.3 Abstraction and separation of responsibilities

Abstraction means using a simple public operation without needing to know all its internal steps.

- A screen can call `ideaDAO.findById(id)` without containing the SQL details.
- `DatabaseConnection.connect()` hides connection setup and foreign-key configuration.
- `PasswordHasher.verify(...)` hides the key-derivation details from the login screen.
- JavaFX controls and JDBC connections are library abstractions the project uses.

This project uses responsibility-based packages and DAOs, but does **not** define a custom abstract base class or a custom service interface as its main architecture. Do not claim it does.

### 6.4 Inheritance and method overriding

`PortalApp extends javafx.application.Application`. This is a direct inheritance example. `PortalApp` overrides `start(Stage)`; the JavaFX runtime calls that lifecycle method to start the application.

This is a straightforward course example of extending a library class and customizing inherited lifecycle behavior.

### 6.5 Polymorphism and dynamic dispatch

The application uses JavaFX event handlers and framework APIs that accept interface types/callbacks. `PortalApp` supplies behavior to button actions, and JavaFX invokes that behavior when an event occurs. The overridden `start` method is also invoked through the JavaFX application lifecycle.

If asked for the strongest explicit example, explain the `Application` subclass/overridden `start` method and how framework dispatch calls it. Do not claim a large custom class hierarchy or extensive runtime polymorphism: the project is not organized around many user-defined subclasses.

### 6.6 Composition and associations

The portal's data relationships show objects connected to other objects:

- An idea has a submitter and category, and may have a helper/reviewer.
- An idea has team members, comments, messages, milestones, and status-history records.
- `PortalApp` holds DAO objects and uses them to coordinate workflows.
- `TeamActionItem` belongs to a milestone; milestones belong to an idea.

In database terms, these become foreign-key and join-table relationships. `idea_members` supports a many-to-many relationship between students and ideas.

### 6.7 Enums

`Role` and `IdeaStatus` define fixed sets of valid values. This is safer and clearer than arbitrary strings in code because callers choose a named constant and switch statements can explicitly handle each known case. The team join request and GUI workspace also represent workflow states.

One nuance: the persistent `model.Idea` currently stores its status as a `String` and validates it against allowed status strings, while `IdeaStatus` exists as a separate enum. The GUI workspace has its own `Status` enum. This is another example of the model/UI representations not being fully unified.

### 6.8 Records, collections, and generics

- `TeamMilestone` and `TeamActionItem` are Java records, concise types intended for data carriers with generated accessors.
- DAOs use generic collections such as `List<Idea>`, `List<Comment>`, and `Map<Integer, ...>`.
- `Optional<User>` / `Optional<Idea>` signal that a lookup may have no result; `OptionalInt` represents an optional primitive ID.
- The GUI workspace uses collections such as `List`, `Set`, and `Map` to organize in-memory UI state.

### 6.9 Exceptions and validation

Database methods declare `SQLException` rather than pretending database failures cannot happen. Password hashing declares `GeneralSecurityException`. The UI validates user inputs and reports operational errors; some workflow methods reject invalid actions with `IllegalArgumentException`.

Explain the difference:

- Validation checks whether input/business data is acceptable.
- Exceptions communicate failures that prevent an operation from completing.
- Database constraints provide another layer against invalid persistent data.

### 6.10 What is not a major demonstrated concept

The project contains search/filtering as a product capability, but do not claim that it implements a sorting/search algorithm from class unless you can point to an actual algorithm in source. Recursion is not a central project feature. Similarly, do not claim the project uses JUnit if describing its checks: the configured checks are executable Java classes wired into Maven's test phase.

## 7. Technology and why it is used

| Technology | Use in this project |
|---|---|
| Java 17 source/target | Main implementation language and OOP foundation. |
| JavaFX 21 | Desktop GUI, JavaFX controls, events, windows, and layouts. |
| CSS | Styles JavaFX screens. |
| SQLite | Local relational database for users, ideas, teams, reviews, and related records. |
| JDBC / SQLite JDBC driver | Java API and driver used to execute SQL and read/write SQLite. |
| Maven | Dependency management, build configuration, application launch plugin, and test/check orchestration. |
| PBKDF2-HMAC-SHA256 | Password hashing with per-password random salt and repeated key derivation. |
| Prepared statements | Parameterized SQL operations; avoid constructing queries by inserting raw user input into SQL text. |
| Git/GitHub | Source control and group collaboration, as documented by the project. |

### What the database contains

The current `database/schema.sql` defines ten tables:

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

There is a documentation mismatch: `docs/general description` describes eight tables, while the current schema has ten because team milestone/action item tables are also present. Use ten when discussing the current schema.

## 8. Testing and verification in the repository

The Maven configuration uses custom executable check classes during the `test` phase. It includes:

- `ReviewDAOCheck`
- `StatusHistoryDAOCheck`
- `UserDAOCheck`
- `TeamManagementDAOCheck`
- `TeamDiscussionDAOCheck`
- `TeamPlanDAOCheck`
- `WindowCheck`
- `PrototypeCheck`

These checks exercise examples such as permitted/forbidden review transitions, status history, role-sensitive operations, team membership, discussion, team planning, and GUI/window behavior. Call them “automated checks” or “executable tests” unless you have verified a JUnit setup; the current Maven configuration invokes Java classes directly.

### Build/run commands

From the project root, with a compatible JDK and Maven installed:

```text
mvn test
mvn javafx:run
```

The Maven file sets `src` as the Java source directory and `test` as the test source directory. The database initializer expects `database/schema.sql` relative to the project working directory. Before presenting, run from the project root and confirm the exact environment and database state. Do not assume the fictional in-memory `Workspace` sample people are real database login accounts.

## 9. Instructor questions and prepared answers

Use the answers as a guide, not a script. Each teammate should personalize answers to their own contribution.

### Product and scope

**Q: What problem does the project solve?**
It gives student innovation ideas a shared record and process. Students can submit and find ideas, teams can coordinate, and admins can review ideas with recorded decisions and feedback instead of relying only on informal messages.

**Q: Who are the users?**
Students, helpers, and admins. Each role has different responsibilities and permitted actions.

**Q: What is the most important feature?**
The complete workflow is the important part: submit an idea, assign support, review it through a defined lifecycle, and preserve feedback/history while teams coordinate.

**Q: What is innovative about it?**
It combines idea intake with review accountability and team-building in one role-aware portal. Explain the value in your college context without claiming the idea is unique worldwide.

**Q: Which features are complete, and what is future work?**
Current features include submission, browsing, role-aware review, helper assignment, team membership/join requests, comments, discussion, history, and team planning. Suggested helper assignment, multiple helpers per idea, and assignment history are documented as future work, not implemented features.

**Q: Can approved ideas return to review or be rejected later?**
No. In version 1, the workflow permits `SUBMITTED → UNDER_REVIEW`, then `UNDER_REVIEW → APPROVED` or `REJECTED`; terminal decisions cannot be moved again.

### OOP and code design

**Q: Where is inheritance used?**
`PortalApp` extends JavaFX `Application` and overrides `start(Stage)`. JavaFX calls this method as part of its application lifecycle.

**Q: What is an example of encapsulation?**
`model.User` and `model.Idea` keep their fields private and expose values through getters; they also provide validity checks. `PasswordHasher` hides construction and exposes only static operations. Some UI workspace types are more mutable, so encapsulation is stronger in some layers than others.

**Q: Where is polymorphism?**
The clearest example is the overridden `start` lifecycle method dispatched by JavaFX. The UI also supplies event behavior through framework callback interfaces. The project does not depend on a large custom inheritance hierarchy.

**Q: Where is abstraction?**
DAOs expose operations such as finding or saving an idea while hiding SQL/JDBC details. `DatabaseConnection` hides connection setup; `PasswordHasher` hides cryptographic derivation details.

**Q: Why use classes instead of putting everything in `Main`?**
Separating the GUI, models, DAOs, database setup, and password utility keeps responsibilities easier to locate, explain, and test than one monolithic entry-point method.

**Q: Why use enums?**
Roles and lifecycle states have a limited set of valid values. Enums make these choices explicit and reduce spelling/value errors compared with freely typed strings. Some persistent model code still stores status as a string, so the representation is not completely unified.

**Q: Does the project use abstract classes or custom interfaces?**
It uses interfaces and abstractions from JavaFX/JDBC libraries, but it does not center its architecture around custom abstract classes or a custom service interface. It uses concrete model, DAO, and GUI classes.

**Q: What is the DAO pattern?**
A Data Access Object groups the SQL for a type of data or operation. For example, `IdeaDAO` handles idea persistence. The UI calls the DAO rather than repeating SQL in every screen action.

**Q: Is the architecture MVC?**
It has some similar separation—GUI, models, and data access—but it is not a strict textbook MVC structure. `PortalApp` coordinates many workflows and calls DAOs directly, and `Workspace` has GUI-facing in-memory types distinct from persistent model types. A dedicated service layer and more unified model would be possible future refactoring.

### Database and security

**Q: Why SQLite rather than an in-memory list or a server database?**
SQLite provides relational persistence without needing a separate database server, making it practical for the scope and desktop demo. The tradeoff is that it is local-file oriented rather than a multi-user hosted deployment.

**Q: What is JDBC?**
JDBC is Java's database connectivity API. The SQLite JDBC driver lets DAO classes open connections, execute prepared SQL, and convert result rows into Java model objects.

**Q: How do you prevent SQL injection?**
DAO queries use prepared statements and bind values separately from SQL text. This is safer than concatenating user-provided strings into a query.

**Q: How are passwords stored?**
As PBKDF2-HMAC-SHA256 hashes with random salts, not plain-text passwords. Verification derives a key from the entered password and compares it with the stored hash.

**Q: Why not encrypt passwords so they can be recovered?**
Authentication needs to verify a password, not recover it. A one-way, salted password hash is the appropriate design: the original password is not stored for later retrieval.

**Q: How are permissions enforced?**
The UI shows role-appropriate options, but restricted DAO/application operations also check the actor and workflow eligibility. The database adds constraints for roles, statuses, and relationships. Hiding a button is not treated as the only check.

**Q: Does the database enforce every business rule?**
No. Foreign keys and `CHECK` constraints enforce some structural rules, while application/DAO logic enforces rules such as actor role and eligibility for a given idea. The two layers work together.

**Q: Why are prepared statements and foreign keys different?**
Prepared statements safely pass query values to SQL. Foreign keys maintain referential integrity so a row cannot refer to a nonexistent related row when enforcement is enabled.

### Team workflow and audit trail

**Q: Why do join requests require creator approval?**
The creator is responsible for their idea's team, so a student does not become a member until the creator makes a decision. Helpers have separate team coordination abilities under their assignment rules.

**Q: What is the difference between admin comments and team discussion?**
Admin comments are official review feedback. Team discussion is for collaboration by the creator, assigned helper, and team members; admins can read the thread.

**Q: Why keep status history if the idea already has a current status?**
The current status answers “where is it now?” History answers “what changed, when, and who made the decision?” It supports accountability and context.

**Q: Why split milestones and action items?**
A milestone is a larger goal for an idea with a due date and status. Action items are smaller tasks under that milestone, with an owner, deadline, and status.

### Testing, limits, and lessons

**Q: How did you test the project?**
The repository configures executable checks for user, review, status-history, team-management, discussion, and planning behavior, plus GUI/window checks. Explain a specific checked rule from the test relevant to the question.

**Q: Are these JUnit tests?**
The configured project checks are executable Java classes invoked directly by Maven's test phase; do not describe them as JUnit tests unless the build is later changed to use JUnit.

**Q: What is one limitation?**
The GUI coordinator is large and directly calls DAOs, and the GUI workspace types are separate from persistent model classes. That makes some state mapping and testing more involved. A future refactor could introduce a service layer and unify or explicitly map presentation/domain models.

**Q: What would you add next?**
The documented directions include suggested/automatic helper assignment, support for multiple helpers, and recording who assigned a helper and when. Another technical improvement would be stronger separation between GUI coordination and business workflows.

**Q: What was the hardest part?**
Answer truthfully from your own contribution. Useful examples include implementing role-specific workflows, keeping review transitions valid, mapping Java objects to relational data, managing team membership, or coordinating the team through version control.

**Q: What did you learn from the project?**
Connect your personal work to OOP and the technologies: organizing code into classes/packages, handling persistent data with JDBC, designing user workflows, validating business rules, testing behavior, and collaborating as a group.

## 10. Notes for accurate presentation

- Use the current schema count of **ten tables**; the older general description says eight.
- Distinguish the persistent `model` classes from the GUI-side `Workspace` state types when discussing architecture.
- The in-memory sample records in `Workspace` are not proof that matching persistent user accounts exist. Verify real demo accounts with the group and do not show personal credentials.
- Team planning is represented in the schema/models/DAO and has checks. Before claiming a particular milestone screen in a live demo, confirm that it is visible and working in the build you will present.
- Do not claim custom algorithms, JUnit, a dedicated service layer, or production hosting unless the repository is changed to include them.
- The final project rubric asks that instructor feedback from the presentation be incorporated into the submitted project. Record each comment, agree on the change, then make and verify any required code updates after the presentation.

## 11. Simple explanation of OOP concepts used in the project

This is the short version of how OOP is used. It should be enough for a presentation, and it avoids overstating concepts that are not strongly demonstrated in the source.

### Class and object

A **class** is a blueprint, and an **object** is one instance created from that blueprint.

- `User` is a class that represents a portal account.
- `Idea` is a class that represents one innovation idea.
- `Category` represents one category.
- `TeamDiscussionMessage` represents one discussion post.
- `IdeaDAO` is a class that provides database operations for ideas.

For example, `new Idea(title, description, categoryId, submittedByUserId)` creates an object for one submitted idea.

### Encapsulation

Encapsulation means keeping data inside a class and providing controlled methods to access or validate it.

- Fields in `model.User`, `model.Idea`, and `model.Category` are `private`.
- Getters such as `getTitle()`, `getRole()`, and `getStatus()` provide controlled access.
- `isValid()` methods check whether an object contains acceptable values.
- `PasswordHasher` uses private methods and private construction because it only provides utility operations.

Good example: `model.Idea` stores the idea title privately and provides `getTitle()` instead of allowing every class to directly change an idea's fields.

### Inheritance

Inheritance allows one class to reuse and extend another class.

- `PortalApp` inherits from JavaFX's `Application` class.
- It overrides the JavaFX `start(Stage)` method.
- JavaFX calls `start(Stage)` when the application starts.

This is a clear inherited behavior, but the project does not contain a large custom inheritance hierarchy.

### Polymorphism

Polymorphism means that the same Java mechanism can invoke different behavior depending on the current object or callback.

- JavaFX calls `PortalApp.start(Stage)` as the application's lifecycle method.
- JavaFX uses event callbacks: a button's `setOnAction(...)` behavior is supplied and invoked by the UI framework.
- The name `start` is resolved for the actual `PortalApp` object, even though JavaFX launches it through the `Application` class.

In this project, polymorphism is mainly demonstrated by JavaFX inheritance and callback behavior, not by many custom subclasses.

### Abstraction

Abstraction hides implementation details behind a simpler operation.

- `IdeaDAO.saveIdea(...)` handles the SQL and JDBC steps, so `PortalApp` does not need to repeat SQL for submission.
- `DatabaseConnection.connect()` hides how a JDBC connection is opened and how foreign keys are enabled.
- `PasswordHasher.verify(...)` hides the password-derived-key algorithm from the login code.
- JavaFX controls hide how buttons, text fields, and windows are drawn and managed.

### Composition

Composition means that classes contain or are associated with other objects or records.

- An idea belongs to a submitter and category.
- An idea may have a helper and an admin reviewer.
- An idea has team members, comments, status history, discussion messages, and team planning records.
- `PortalApp` is composed of several DAO objects.
- A team milestone can contain action items.

In the database, these relationships are represented by foreign keys and join tables.

### Association and aggregation

The project uses associations between domain objects:

- An idea is submitted by a user.
- A team member is associated with both an idea and a user.
- A comment belongs to an idea and is written by an admin.
- A status-history record belongs to an idea.
- A join request connects a student to an idea.

An idea and its team are not the same object. Their relationship is stored and represented through IDs and join-table records.

### Enums

An enum represents a small, fixed set of values.

- `Role` contains `STUDENT`, `HELPER`, and `ADMIN`.
- `IdeaStatus` contains `SUBMITTED`, `UNDER_REVIEW`, `APPROVED`, and `REJECTED`.
- `Workspace.Status` also gives GUI-side names to the lifecycle states.
- `TeamJoinRequest.Status` represents pending, approved, or rejected requests.

Enums make valid choices explicit instead of accepting unrestricted strings.

### Constructors and methods

Constructors initialize objects. Methods perform operations or return information.

- `User` constructors initialize account fields.
- `Idea` constructors initialize idea fields.
- `Idea.isValid()` validates idea data.
- `IdeaDAO.findById(...)` retrieves an idea.
- `ReviewDAO` records a review change.
- `TeamPlanDAO.createMilestone(...)` creates a team milestone.

### Collections and generics

The project stores and processes groups of objects with collections.

- `List<Idea>` represents a list of ideas.
- `List<User>` represents a list of accounts.
- `List<Comment>` represents comments for one idea.
- `Set<Person>` represents a UI idea's team in `Workspace.Idea`.
- `Map<Integer, IdeaStatus>`-type patterns or `Map` objects are used where values are associated with IDs.
- `Optional<User>` or `Optional<Idea>` represents a search that may return no account or idea.

Generics let these collections specify the object type. For example, `List<Idea>` is a list specifically for `Idea` objects.

### Records

Java records provide a concise way to define immutable data carriers.

- `TeamMilestone` stores milestone ID, idea ID, title, goal, due date, and status.
- `TeamActionItem` stores action-item data, its milestone, owner, due date, and status.

The record automatically provides a constructor, accessors, `equals`, `hashCode`, and `toString`.

### Static methods and utility classes

Static methods belong to a class rather than an individual object.

- `PasswordHasher.hash(...)` generates a password hash.
- `PasswordHasher.verify(...)` checks a password.
- `DatabaseConnection.connect()` opens a database connection.
- `PortalApp.label(...)`, `PortalApp.button(...)`, and `PortalApp.title(...)` provide reusable JavaFX UI helpers.

### Exceptions

Exceptions communicate failures that can occur during processing.

- DAO methods use `SQLException` for database failures.
- `PasswordHasher` uses `GeneralSecurityException` for cryptographic operations.
- Invalid workflow or constructor input can use `IllegalArgumentException`.
- JavaFX operations can also fail, so `PortalApp.start(...)` catches database initialization errors and displays an initialization message.

### Overloading

Overloading provides more than one constructor or method with the same name but different parameters.

- `model.User` has several constructors for creating users with different levels of profile information.
- `model.Idea` has a shorter constructor for a new idea and a longer constructor for a record loaded from the database.

### Validation

Validation is a separate OOP responsibility used with model objects and DAOs.

- `User.isValid()` checks account fields.
- `Idea.isValid()` checks title, description, category, submitter, IDs, and status.
- `ReviewDAO` and `StatusHistoryDAO` restrict status changes to allowed workflow transitions.
- DAO team operations verify the actor's role and relationship to the idea.

## 12. The complete project flow in OOP terms

1. Java launches `Main`, which starts the JavaFX `Application` subclass `PortalApp`.
2. `PortalApp` creates the JavaFX interface and coordinates role-specific workflows.
3. `PortalApp` constructs or receives model objects such as `User`, `Idea`, `Comment`, or team records.
4. DAO objects use JDBC and prepared statements to store or retrieve objects.
5. `DatabaseConnection` establishes the SQLite connection and initializes tables from `schema.sql`.
6. Model methods and DAO checks validate information and protect workflow rules.
7. JavaFX controls display returned objects and collections back to the user.

This is the project's main practical use of OOP: it divides the application into domain objects, GUI coordination, database operations, and security utilities. The roles, idea lifecycle, teams, and review rules are represented by classes and enums, while the DAOs keep SQL separate from the interface.

## 13. Main OOP concepts and component connection

### The five OOP concepts to emphasize

| OOP concept | Specific use in this project | Accurate code example |
|---|---|---|
| **Encapsulation** | A model stores its data privately and exposes it through constructors, getters, and validation methods. | `User` keeps fields such as `email`, `role`, and `passwordHash` private. `Idea.isValid()` validates title, description, category, submitter, and status. |
| **Abstraction** | A calling object performs an operation without knowing the SQL, JDBC, or cryptographic implementation. | `PortalApp` calls `IdeaDAO.saveIdea(...)` instead of writing JDBC code inside a button handler. `PasswordHasher.verify(...)` hides PBKDF2 details. |
| **Inheritance** | JavaFX functionality is reused by a project-specific application class. | `PortalApp` extends `Application` and overrides `start(Stage)`. JavaFX calls this method to launch the interface. |
| **Polymorphism** | JavaFX calls behavior supplied for the actual application or event object. | JavaFX calls the overridden `PortalApp.start(...)` method. Button callbacks use event behavior supplied by `setOnAction(...)`. |
| **Composition** | A large system object is built from smaller objects and data-access components. | `PortalApp` holds Category, User, Idea, Review, Comment, Team, and Status DAO objects. A model idea is associated with a submitter, category, helper/reviewer, team, comments, history, and planning records. |

Other supporting concepts used by the project are:

- **Association:** `IdeaMember` connects an idea and a user, and `Comment` connects an admin, idea, and comment text.
- **Enums:** `Role` limits accounts to `STUDENT`, `HELPER`, or `ADMIN`; `IdeaStatus` limits idea state to the four review statuses.
- **Records:** `TeamMilestone` and `TeamActionItem` are immutable-style data records used for team planning.
- **Generics:** `List<Idea>`, `List<User>`, `Optional<Idea>`, and `Map` objects specify and safely group the types of values handled.
- **Constructors and overloading:** `User` and `Idea` provide multiple constructors for creating new objects or reconstructing database records.
- **Exception handling:** DAOs declare or catch `SQLException`; password operations report `GeneralSecurityException`; invalid workflow calls use `IllegalArgumentException`.

Do not claim that the project uses a custom abstract class or a large custom inheritance hierarchy. Its strongest inheritance example is JavaFX's `Application` class. The project has interfaces from JavaFX and JDBC, but it does not define an elaborate custom interface hierarchy.

### How all components are connected

```text
Main
  |
  | calls Application.launch(...)
  v
PortalApp extends Application
  |
  | creates the JavaFX screen
  | holds the DAO objects
  | keeps role/view state
  v
GUI controls and PortalApp workflow methods
  |
  | read text selections, button actions, and current user/idea
  v
Model objects
  | User, Role, Idea, IdeaStatus, Category, Comment,
  | TeamMember, TeamJoinRequest, TeamDiscussionMessage,
  | TeamMilestone, TeamActionItem
  v
DAO objects
  | UserDAO, IdeaDAO, CategoryDAO, ReviewDAO, CommentDAO,
  | IdeaMemberDAO, TeamJoinRequestDAO, StatusHistoryDAO,
  | TeamDiscussionDAO, TeamPlanDAO
  v
DatabaseConnection
  |
  | opens JDBC connection
  | enables SQLite foreign keys
  v
SQLite database
  |
  | users, categories, ideas, membership, requests,
  | comments, discussion, planning, and status history
  v
Model objects / lists are returned
  |
  v
PortalApp updates the JavaFX interface
```

### Example: idea submission

1. The student enters a title, description, and category in a JavaFX form.
2. `PortalApp` validates the input and creates or obtains the required model values.
3. `IdeaDAO` uses a prepared JDBC statement to insert the idea.
4. `IdeaMemberDAO` adds the student as the team creator.
5. `DatabaseConnection` supplies the SQLite connection and foreign-key setting.
6. The database stores the idea and membership records.
7. `IdeaDAO`/`IdeaMemberDAO` return success or loaded data to `PortalApp`.
8. `PortalApp` refreshes the Java screen and shows the new idea.

### Example: administrator review

1. The admin selects an idea in the JavaFX review screen.
2. `PortalApp` checks the current role and status.
3. `ReviewDAO` records the status transition.
4. `CommentDAO` stores required feedback when rejecting or adding an official comment.
5. `StatusHistoryDAO` records the old status, new status, admin, and timestamp.
6. `DatabaseConnection` and SQLite enforce constraints and relationships.
7. `PortalApp` reloads the idea state and displays the updated status/history.

### Example: login

1. The user enters an email and password in JavaFX.
2. `PortalApp` calls `UserDAO.findByEmail(...)`.
3. `UserDAO` returns a `User` object containing a stored password hash and role.
4. `PasswordHasher.verify(...)` derives the submitted password using the stored salt and PBKDF2 parameters.
5. If valid, `PortalApp` stores the current user and opens the dashboard for that `Role`.
6. The role determines which menus and actions are shown.

### Example: team discussion and planning

1. `PortalApp` determines whether the current user is allowed to read or post.
2. `TeamDiscussionDAO` or `TeamPlanDAO` receives the actor, idea, and operation.
3. The DAO uses SQL and role/team checks to determine whether the operation is allowed.
4. SQLite stores the message, milestone, or action item.
5. DAOs return model objects or `List` collections.
6. `PortalApp` converts the returned records into JavaFX panels and controls.

### One-sentence explanation for a presentation

The project uses OOP to divide the system into objects for users and ideas, a JavaFX application for the interface and workflow, DAO classes for JDBC/database operations, a database connection for SQLite setup, and utility classes for security. A screen action travels from `PortalApp` to a DAO and model/data record, then through `DatabaseConnection` to SQLite; the result is returned through the DAO and displayed by JavaFX.

## 14. Simple technical explanations

### Maven

- Maven is a build and dependency tool used to run the project.
- It downloads required libraries from the project configuration.
- This project uses Maven for JavaFX 21 and SQLite JDBC dependencies.
- The `pom.xml` file defines the Java source folders, dependencies, run plugin, and automated check classes.
- Main commands:
  - `mvn test` — builds the project and runs the configured check classes.
  - `mvn javafx:run` — launches the JavaFX application.

### JDBC

- JDBC is the Java API used to communicate with the SQLite database.
- `DatabaseConnection` uses JDBC's `DriverManager` to open a `Connection`.
- DAOs use `PreparedStatement` objects to execute SQL with supplied values.
- `ResultSet` contains returned database rows, which are converted into Java model objects.
- JDBC is the connection between the Java application and SQLite.

### DAO

- DAO means **Data Access Object**.
- A DAO contains database operations for one area of the project.
- For example:
  - `UserDAO` handles user records.
  - `IdeaDAO` handles ideas.
  - `ReviewDAO` handles review status changes.
  - `TeamDiscussionDAO` handles discussion messages.
- `PortalApp` calls DAOs instead of putting all SQL inside the JavaFX interface code.
- DAOs return model objects, lists, or success/failure results to the application.

### Generics and collections

- Collections store groups of objects.
- We use `List` for lists such as ideas, users, comments, and discussion messages.
- We use `Set` in the GUI workspace to store members of an idea team.
- We use `Map`-based structures where values are associated with IDs or other keys.
- We use `Optional<User>` and `Optional<Idea>` when a database lookup may return no result.
- Generics tell Java which type a collection contains:
  - `List<Idea>` is a list of `Idea` objects.
  - `List<User>` is a list of `User` objects.

### PasswordHasher

- `PasswordHasher` handles account password hashing and verification.
- It does not save passwords as plain text.
- When creating or changing a password, it generates a random salt and uses **PBKDF2-HMAC-SHA256** with 600,000 iterations.
- The stored hash value includes the algorithm, iteration count, salt, and derived key.
- When signing in, `verify(...)` reads the stored hash, derives a key from the entered password using the stored salt, and safely compares the values.
- Using a random salt means two users with the same password receive different stored hashes.

## 15. Short answers for questions during the demo

These are brief explanations of how the demonstrated features work internally.

### Timestamps

Most persisted timestamps are generated by SQLite through `DEFAULT CURRENT_TIMESTAMP` when a row is inserted, such as an idea's `created_at` or a join request's `requested_at`. Some temporary in-memory UI activity uses Java's `LocalDateTime.now()`.

### Login

`PortalApp` asks `UserDAO` to find the account by email. `PasswordHasher` verifies the entered password against the stored PBKDF2 hash. The application then keeps the signed-in user's ID and role for the current session.

### Role-based system

Each account has a stored `Role`: `STUDENT`, `HELPER`, or `ADMIN`. `PortalApp` uses that role to show the appropriate dashboard and controls, while application/DAO operations also check role and eligibility before allowing restricted actions.

### Submitting an idea

The JavaFX form validates the title, description, and category. `PortalApp` creates an `Idea`, and `IdeaDAO` saves it using a JDBC prepared statement. SQLite supplies the creation timestamp, and the DAO records the initial status-history entry.

### Requesting to join a team

`TeamJoinRequestDAO` saves a pending request when the requester is a student, is not the creator, and is not already a member. The creator can approve or reject it. Approval inserts the requester into the team's membership table and updates the request in a database transaction.

### Team Discussion panel

The panel displays messages loaded by `TeamDiscussionDAO`. The creator, team members, and assigned helper can post eligible messages; admins can read the thread but the panel is read-only for them. Each message is stored with its author and database-generated timestamp.

### Team milestones and action items

The idea creator or assigned helper can add a milestone with a goal and due date, then create action items under it with an owner and due date. `TeamPlanDAO` checks that the actor and action-item owner are eligible for the idea/team. Participants can update progress according to the ownership/management rules.

### Browsing and filtering ideas

The interface collects the selected keyword, category, and status filters. `PortalApp` loads the relevant ideas through `IdeaDAO` and displays the matching results; helpers are limited to assigned ideas.

### Assigning a helper

An admin selects a helper from the eligible helper list. The assignment is saved through the idea data-access operation, which updates the idea's `helper_id`; the helper then sees the idea in their assigned-work view.

### Reviewing an idea and leaving feedback

`ReviewDAO` accepts only allowed transitions: `SUBMITTED` to `UNDER_REVIEW`, then to `APPROVED` or `REJECTED`. It updates the idea and records status history transactionally; any supplied official feedback is saved as a comment. A rejection requires a non-empty explanation.

### Difference between comments and discussion

Admin comments are official review feedback. Team Discussion is a separate collaboration thread for progress updates and questions. Both are stored separately and shown in the idea detail view.

### Category “Other”

When a student enters a custom category, the application checks whether the category already exists and reuses it if so. Otherwise it saves the new category and associates the idea with it.

### Important implementation caveat

The submission workflow creates the idea and initial status-history entry in SQLite. The current GUI also adds the creator to its in-memory `Workspace` team, but the inspected submission path does not call `IdeaMemberDAO` to persist that creator in `idea_members`. Do not claim that creator membership is saved to the database unless the team has verified or corrected this behavior.
