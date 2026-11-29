package demo;

import dao.CommentDAO;
import database.DatabaseConnection;
import model.Comment;

public class CommentDemo {
    private static final String INVALID_ID_MESSAGE = "Both IDs must be positive integers.";

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.out.println("Usage: demo.CommentDemo <existing-idea-id> <existing-admin-id>");
            return;
        }

        int ideaId;
        int adminId;
        try {
            ideaId = Integer.parseInt(args[0]);
            adminId = Integer.parseInt(args[1]);
        } catch (NumberFormatException exception) {
            System.out.println(INVALID_ID_MESSAGE);
            return;
        }
        if (ideaId <= 0 || adminId <= 0) {
            System.out.println(INVALID_ID_MESSAGE);
            return;
        }

        DatabaseConnection.initialize();
        CommentDAO commentDAO = new CommentDAO();

        Comment emptyComment = new Comment(ideaId, adminId, "");
        System.out.println("Empty comment accepted: " + commentDAO.saveComment(emptyComment));

        Comment validComment = new Comment(ideaId, adminId, "Great idea! Please add more details.");
        System.out.println("Valid comment saved: " + commentDAO.saveComment(validComment));

        System.out.println("\nFetching comments for Idea " + ideaId + ":");
        for (Comment comment : commentDAO.getCommentsForIdea(ideaId)) {
            System.out.println("- #" + comment.getCommentId() + " " + comment.getCommentText()
                    + " (Saved at: " + comment.getCreatedAt() + ")");
        }
    }
}
