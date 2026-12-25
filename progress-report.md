# Student Innovation Idea Portal — Team Progress

**Last updated:** December 24, 2026
update this file when you change someting meaning full or when major functionalities are implemented

## What the project does

A JavaFX desktop portal using a local SQLite database. Students can register, sign in, submit ideas, browse and filter ideas, and join teams. Admin and helper screens support idea review and helper assignment.

## Super-admin configuration

- The super-admin email is defined once in `src/gui/PortalApp.java` as `SUPER_ADMIN_EMAIL="barkoklord@gmail.com"`.
- To change the super-admin, edit only that constant and restart the app.
- An existing account with that email is promoted to `ADMIN` during startup. If the account does not exist yet, registering it normally with that email automatically promotes it to `ADMIN` at sign-in.
- The super-admin is protected from role changes. The super-admin can use **Users** to assign any other account as `STUDENT`, `HELPER`, or `ADMIN`.

## Team and helper rules

- Students request to join an idea team from Browse Ideas. They become members only after the idea creator approves; pending requests are saved in SQLite.
- The idea creator can approve or decline pending requests. Only the creator can decide, and approval and membership are saved together.
- Helpers may organize student teams only for ideas assigned to them: add any eligible student directly, remove student members, and coordinate the group.
- Students who request to join themselves still need the idea creator’s approval; helper-added members do not.
- Helpers, idea creators, and team members can post attributed progress updates and questions in the persisted Team Discussion for that idea. Admins can read discussions but use the separate Admin Feedback area for review notes.
- Idea creators and assigned helpers can create team milestones and action items, assign work to a team participant, and update milestone progress. Item owners can update their own action-item status; creators and assigned helpers can update any action item. Team members can view the plan, and narrative progress stays in Team Discussion.
- Team plan creation and progress permissions are enforced in the DAO against persisted idea roles and membership; administrators retain read-only visibility.
- Helpers may not review or approve/reject ideas, assign helpers, or manage categories or account roles.
- Admins assign helpers and retain review and account-management permissions. The super-admin can manage all account roles.

## Completed

- Student accounts and submitted ideas are saved in SQLite.
- Team membership is saved and loaded from SQLite.
- Admin helper assignments are saved and assigned-idea lists load from SQLite.
- Admin review decisions, status history, and feedback/comments are saved and reloaded from SQLite.
- Review status, history, and decision feedback are written together; new ideas save their initial submitted event.
- Admin category additions and renames, and user-role changes, are saved in SQLite; changed roles are used at next sign-in.
- `barkoklord@gmail.com` is protected as the super-admin. The super-admin is always restored to the `ADMIN` role, can promote or demote other users, and cannot demote their own account. Normal registration still creates `STUDENT` accounts.
- The standalone JavaFX prototype checks passed for team joining and helper assignment.
- The prototype workflow regression check passed for student join requests, creator-only approval, membership persistence, and reloading the approved team after restarting the app.
- Assigned helpers can add eligible students directly and remove non-creator student members; DAO checks verify that other helpers cannot modify the team and the creator cannot be removed.
- Assigned helpers, the creator, and team members can post Team Discussion updates; unrelated students and helpers cannot post to that idea, and Admin Feedback remains separate.
- Review workflow and DAO transaction checks passed.
- Category and user-role UI and DAO checks passed.
- Full role-workflow checks passed after reopening a fresh application instance, including team membership, helper assignments, reviews, feedback, categories, and roles.
- `mvn test` now compiles and runs the DAO checks plus JavaFX window and end-to-end workflow checks; failures fail the build.
- Team milestones and action items persist in SQLite with due dates, owners, goals/details, and progress statuses. DAO regression checks cover persistence, participant-only ownership, manager-only creation, unauthorized updates, and progress changes; the check runs through `mvn test`.
- Users can open **My Profile** by clicking anywhere in the profile identity area (avatar, name, role, or surrounding padding), edit their display name and bio, select a department, and change their password after verifying the current password. Profile fields persist in SQLite, and startup upgrades existing user tables with safe defaults.

Latest pushed feature code: commit `8fa0d4b` (Barkot Desalegn). Barke-D completed restart-level integration QA and added an automated regression check.

History cleanup: Ebise's team-membership commit is now `e1adaea`, with Ebise retained as author and committer and the Copilot co-author trailer removed. The remaining `fix/compact-portal-layout` branch was also rewritten and force-pushed from `cd74ec7` to `123fa8a`; nine affected commits were rewritten, with no additional signed commits. The branch trees are unchanged.

No remote branch head contains the old target now. GitHub's read-only `refs/pull/5/head` still points to the old commit, and contributor statistics may take time to refresh.

## Team roles and status

| Team member | Owns | Done when | Status |
|---|---|---|---|
| **MulugetaDejene** | Original implementation of team membership and helper-assignment persistence (commit `589ebb3`). | Membership and helper assignments remain after restart. | Completed; ownership transferred to Barke-D. |
| **EbiseSoboka** | Persist admin review decisions, feedback/comments, and status history; show them in idea details. | Review state and feedback survive restart and display for the right users. | Implemented and committed as `0e11184`; UI and DAO checks passed. |
| **naolejigu** | Persist admin category changes and user-role changes; update DAOs and management screens. | Changes remain after restart and are reflected at sign-in. | Implemented and pushed as `affe027`; UI and DAO checks passed. |
| **Barke-D** | Take ownership of team membership/helper persistence; coordinate integration, test the complete role workflows, fix cross-feature issues, and update project documentation. | The student → admin/helper → student flow works using saved data. | Restart-level integration QA passed; regression check added. |

## Remaining gaps

- An interactive smoke test against the normal local database remains.

## Git and update conventions

- For future commits and pushes, use the contributing member's Git identity. Never add Copilot, AI, bot, or other AI-related attribution as a co-author, committer, or contributor.
- Update this report briefly whenever a task is completed or its status changes.