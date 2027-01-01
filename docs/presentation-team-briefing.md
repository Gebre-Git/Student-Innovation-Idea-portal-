# Student Innovation Idea Portal
## CS 2010 Final Presentation and Team Briefing

This briefing is based on the project documentation, Java source, database schema, and checks in the repository. It is intended to help the five group members tell one consistent story and prepare a short live demo. It does not change or prescribe changes to the application code.

## 1. Project in one minute

The Student Innovation Idea Portal is a Java desktop application for SIT students to submit innovation ideas, find teammates, and follow progress through a documented review process. It addresses the problem of ideas being shared informally in group chats and conversations, where they can be overlooked and have no clear owner, review status, or follow-up.

The portal gives an idea a category, submitter, team, status, and review history. Students submit and discover ideas; helpers coordinate teams assigned to them; administrators assign helpers and make official review decisions. Team members can also use milestones and action items to organize work.

**One-sentence value statement:** The system turns informal student ideas into trackable, reviewable projects with clear roles and accountability.

## 2. Presentation target and timing

The total slot is 15 minutes, including questions. Aim for about 10–11 minutes of prepared material, a 2–3 minute demo, and 2–3 minutes of Q&A. Have a hard stop plan so the demo does not consume the question time.

The intended division is one main slide presenter, one live-demo operator, and three subject-matter Q&A responders. The rubric also says participation should be equal and grading is individual. Q&A volume is unpredictable, so do not rely on being asked a question as someone's only contribution. Give each of the five people a planned, short speaking moment, and have each person answer questions in their area.

| Person | Main responsibility | Planned speaking moment |
|---|---|---|
| 1 | Main presenter and timekeeper | Introduce the problem, solution, and roadmap; make concise transitions between speakers. |
| 2 | Demo operator | Drive the application and narrate the student-to-review/team workflow instead of silently clicking. |
| 3 | OOP/design responder | Briefly explain the role/model design, packages, and how Java concepts appear in the code. |
| 4 | Database/workflow responder | Briefly explain persistence, idea status changes, join requests, and recorded feedback/history. |
| 5 | Technology/testing responder | Briefly explain JavaFX, JDBC/SQLite, password hashing, and the checks/tests; answer advanced-technology questions. |

Keep each planned contribution to roughly 45–75 seconds. The main presenter can retain control of the slides while explicitly handing off to each teammate. Rehearse the transitions and keep individual contributions comparable.

## 3. PowerPoint slide points

Use these as main notes, not paragraphs to paste onto slides. Prefer a diagram, screenshot, or a few keywords over dense text.

### Slide 1 — Title and team
- Student Innovation Idea Portal
- CS 2010 OOP Final Project
- Group members and their presentation responsibilities
- GitHub repository/link, if the instructor expects it in the presentation

### Slide 2 — The problem
- Ideas are often shared informally in chats and conversations.
- Ideas can be lost, overlooked, or never reviewed.
- Without a shared record, students may not know an idea's status, team, or next step.
- State the target users: SIT students, helpers, and administrators.

### Slide 3 — Our solution and goals
- One portal to submit, browse, and track innovation ideas.
- A defined review process with a recorded decision and feedback.
- Team formation and helper support.
- A shared record of statuses, comments, discussion, and work planning.

### Slide 4 — User roles and permissions
- **Student:** submit ideas; browse/filter; request to join; track own submissions and teams.
- **Helper:** view assigned ideas; coordinate eligible team members; contribute to team discussion and planning.
- **Admin:** review ideas; assign helpers; change review status; comment; manage users/categories.
- Explain that role checks are enforced in application/data operations, not only by hiding interface controls.

### Slide 5 — Idea lifecycle
- Show the path: `SUBMITTED → UNDER_REVIEW → APPROVED` or `REJECTED`.
- New submissions start at `SUBMITTED`.
- An admin moves an idea into review and records an approval or rejection.
- Rejection requires explanatory feedback.
- Each successful status change has a history entry.
- Approved and rejected ideas are final in version 1.

### Slide 6 — Main features
- Idea submission with title, description, and category.
- Browse and filter by category, status, or keyword.
- Student join requests with creator approval/decline.
- Admin assignment of one helper to an idea.
- Admin comments and a separate team discussion thread.
- Student “My Ideas” and “My Teams”; role-specific helper and admin views.
- Team planning: milestones with goals/due dates and action items with owners, due dates, and statuses.

### Slide 7 — How the application is organized
- Diagram: JavaFX UI (`gui`) → data access objects (`dao`) → database connection/schema (`database`) → SQLite.
- Models (`model`) represent domain data and roles/statuses; security code handles password hashing.
- `Main` starts the JavaFX application; `PortalApp` coordinates screens and workflows.
- Explain the DAO pattern in plain language: the screen asks a DAO to load/save data, and the DAO contains the SQL.
- Be candid: there is no separate service layer in the current organization; `PortalApp` coordinates workflows and calls DAOs.

### Slide 8 — OOP and course concepts in our project

Use this slide to connect the implementation to the actual course topics. Explain examples rather than claiming every topic is a major feature.

| Course topic | Project connection to explain |
|---|---|
| Classes, objects, methods, packages | Users, ideas, categories, milestones, and action items are represented in model classes/records; code is separated into packages by responsibility. |
| Strings, input/output, control flow | JavaFX forms take user input; the application validates it and chooses workflow actions based on role/status. |
| Enums | Roles and fixed choices/statuses are represented with constrained values where defined in the models. |
| Collections and generics | DAOs return typed collections such as lists of ideas, comments, messages, milestones, and action items. |
| Interfaces and exceptions | JDBC and JavaFX APIs use interfaces; database operations can report SQL exceptions. Mention a concrete source example if asked. |
| Inheritance / dynamic dispatch | JavaFX applications participate in the framework's application lifecycle. Show a concrete override or polymorphic call from source if you want to claim this as a project example. |
| Unit testing | The repository includes focused executable DAO checks for review/history, discussion, team management/planning, and user behavior. Describe these accurately; do not call them JUnit tests unless the project actually uses JUnit. |

Do not force-fit recursion, sorting/search algorithms, command-line arguments, or arrays if you cannot point to a real example in the code. Searching/filtering records is a feature, but it does not by itself demonstrate implementing a search algorithm.

### Slide 9 — Technologies beyond the core course
- **JavaFX 21 + CSS:** desktop graphical interface.
- **SQLite + JDBC:** persistent relational storage and Java/database connectivity.
- **Maven:** project dependency/build/run management.
- **PBKDF2-HMAC-SHA256:** salted password hashing rather than storing plain-text passwords.
- **Prepared statements and foreign keys:** safer SQL parameter handling and relational integrity.
- These are useful extensions beyond basic console Java; briefly say what problem each solves.

### Slide 10 — Live demo

Show one short, coherent workflow. Prefer prepared demo accounts and seeded data; verify them before presentation day.

1. Sign in as a student and show the student view.
2. Submit an idea (or open a prepared example) and show its initial `SUBMITTED` status.
3. Show browsing/filtering or the idea detail; show joining/team membership if time allows.
4. Sign in as an admin, assign a helper, move the idea to `UNDER_REVIEW`, and show where feedback/decision is recorded. If rejection is demonstrated, show the required comment.
5. If time permits, show the helper/team view and a milestone/action item, or show status history as evidence of accountability.

Avoid trying to demonstrate every screen. If account switching or database setup is slow, use screenshots as a backup and explain what the live application would show. Do not display real passwords or personal data.

### Slide 11 — What we learned / conclusion
- Applying object-oriented organization to a multi-role application.
- Connecting a GUI to a relational database through JDBC/DAOs.
- Modeling roles, relationships, constraints, and a review lifecycle.
- Testing important data/workflow rules.
- Close with the outcome: ideas have a record, a review path, and a way for teams to coordinate.

### Slide 12 — Questions
- Invite questions.
- Each teammate owns an area: presentation/product, demo/UI, OOP/design, database/workflow, and technologies/testing.
- Keep answers brief; explain the decision and point to a screen/class/table when useful.

## 4. Suggested 15-minute run of show

| Time | Segment | Lead |
|---|---|---|
| 0:00–1:30 | Title, problem, users | Person 1 |
| 1:30–3:00 | Solution and roles | Person 1, hand off to Person 3 |
| 3:00–4:30 | OOP/design and architecture | Person 3 |
| 4:30–6:00 | Lifecycle, persistence, and team workflow | Person 4 |
| 6:00–9:00 | Live demo | Person 2 |
| 9:00–10:15 | Advanced technologies and tests | Person 5 |
| 10:15–12:00 | Main takeaway / transition to questions | Person 1, all members ready |
| 12:00–15:00 | Q&A | All; relevant subject-matter responder leads |

If the instructor expects the three Q&A members to speak only in Q&A, still give them a planned short contribution before the demo or conclusion; otherwise equal participation is not guaranteed. Reduce slide detail rather than cutting Q&A.

## 5. Teammate project reference

### Who uses it and what they can do

The application has three roles, each with a distinct purpose:

- **Students** submit ideas, browse/search, request to join another student's team, and track their submissions and memberships. A new idea's creator is added as a team member. A student join request must be decided by the idea creator.
- **Helpers** see ideas assigned to them, support teams, and use team coordination features. A helper can add eligible registered students and remove non-creator student members. Helpers cannot review ideas or manage accounts.
- **Admins** review all ideas, assign one helper, change status, record approval/rejection, add official feedback, and manage users/categories. The configured super-admin has full admin access and cannot have their role changed in the UI.

### Main workflow and records

An idea belongs to a category and submitter, may have one assigned helper and one reviewing admin, and has a status. Its lifecycle is:

`SUBMITTED → UNDER_REVIEW → APPROVED | REJECTED`

Status moves outside the permitted workflow are blocked by application logic. Each successful move records old/new status, the admin, and time in status history. Rejection requires an explanatory comment. Admin comments are official feedback and are separate from the team discussion thread.

The collaboration features include:

- **Team join requests:** student requests are recorded; the creator approves or rejects them; duplicate memberships are blocked.
- **Team discussion:** the creator, assigned helper, and team members can post attributed progress updates/questions; admins can read the thread.
- **Milestones and action items:** milestones have goals, due dates, and statuses; action items have details, an owner, due dates, and statuses. The DAO checks that creation and updates are performed by eligible actors for the relevant idea/team.
- **Categories:** predefined categories are available. “Other” can be used to add a new category, with matching that ignores case and extra spaces; “Other” itself is not saved as a category.
- **Overviews:** students have “My Ideas” and “My Teams”; helpers see assigned ideas/team information; admins get status counts and recent submissions.

### Architecture and storage

The project is a Java desktop application. JavaFX provides the user interface, CSS styles it, Maven manages the build/dependencies, and SQLite stores the persistent data through JDBC.

| Area | Responsibility |
|---|---|
| `Main` | Application entry point. |
| `gui` | JavaFX screens, user interaction, and workflow coordination. |
| `dao` | SQL/data-access operations, such as idea, category, review, member, comment, discussion, history, and team-plan operations. |
| `database` | Opens SQLite connections, enables foreign keys, and initializes the schema. |
| `model` | Domain data, roles, statuses, and team-planning records. |
| `security` | Password hashing and verification. |

`PortalApp` coordinates UI workflows and calls DAOs directly; the current project does not have a separate service package.

The schema includes records for users, categories, ideas, team membership, join requests, comments, discussion messages, status history, team milestones, and action items. An idea has one category and one submitter; students and ideas have a many-to-many team relationship through `idea_members`.

### Security and data integrity points to explain

- Passwords are stored as salted PBKDF2-HMAC-SHA256 hashes, not plain text.
- SQL values are supplied through prepared statements.
- SQLite foreign-key enforcement is enabled for connections.
- Role-sensitive operations have application/data-access checks; a hidden button is not the only authorization measure.
- Database constraints restrict role/status values and prevent some invalid or duplicate records.

Do not say the database alone enforces every role rule: the project documentation notes that some constraints (such as ensuring an assigned helper has the helper role) are enforced by application logic.

### Course concepts and honest framing

The clearest course connections are classes/objects/methods, package organization, strings and input handling, control flow, enums/fixed statuses, collections/generics, exception handling, and executable tests. JavaFX, JDBC, SQLite, Maven, CSS, and password hashing demonstrate work beyond a basic console-only assignment.

When discussing inheritance or polymorphism, have a concrete source example ready (for example, the JavaFX application lifecycle and an overridden method). Do not claim the project demonstrates recursion or a custom sorting/search algorithm unless the presenter can show the exact implementation.

## 6. Demo and Q&A preparation checklist

### Before the presentation
- Open the project and confirm it builds/runs on the presentation machine.
- Confirm demo database setup, test accounts, and roles; do not assume credentials from memory.
- Seed safe, fictional data for at least one idea in each useful state and one team.
- Rehearse account switching and know how to reset/reseed the demo if needed.
- Capture screenshots as a fallback for slow or unreliable screens.
- Agree who answers questions about UI, OOP, database, security, and testing.
- Each member should be ready to explain their own contribution and one design decision.

### Likely questions

**Why JavaFX instead of a console application?**
It provides a desktop GUI suited to form-based submission, role-specific dashboards, and browsing records.

**Why SQLite?**
It provides persistent relational storage in a lightweight, local database appropriate for this project's scope and demo.

**How are passwords protected?**
The application stores salted PBKDF2-HMAC-SHA256 hashes and verifies passwords against the hash.

**How do you prevent SQL injection?**
DAO queries use prepared statements with parameter values instead of concatenating user input into SQL.

**How does the system stop a student from performing admin actions?**
The application checks the actor's role for restricted operations; hiding controls alone is not the security boundary.

**Why have both comments and team discussion?**
Admin comments are official review feedback; team discussion is for attributed collaboration among the idea's participants/helper. Admins can read the discussion.

**What would you improve next?**
Potential extensions include suggested helper assignment, multiple helpers per idea, and recording helper assignment history. Describe these as future work, not implemented features.

**What was challenging or learned?**
Choose a real example from your own work: coordinating role-specific permissions, connecting JavaFX workflows to JDBC/SQLite, validating state transitions, or collaborating through Git and pull requests. Each member should answer from personal contribution, not memorize the same generic answer.

## 7. Accuracy notes before making final slides

- The general description documents eight database tables, while `database/schema.sql` also defines `team_milestones` and `team_action_items` (ten tables total). For the presentation, describe the current schema as having ten tables and update any copied diagram/count in the final project documentation if appropriate.
- Team planning is implemented in the schema, models, DAO, and DAO checks. Include it as a project feature, but demo it only if the current GUI exposes it and the demo is reliable.
- Verify which slides/screens are available in the current build rather than promising a feature based only on an older description or prototype.
- Confirm the exact run instructions and demo accounts from the project's current setup. Do not invent or expose credentials.
- The rubric says final code should incorporate feedback from the presentation before the January 1 submission. Assign one teammate to record comments/action items during Q&A; make code changes only after the group agrees and tests them.
