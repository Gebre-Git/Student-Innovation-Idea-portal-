package demo;

import dao.CommentDAO;
import database.DatabaseConnection;
import model.Comment;

public class CommentDemo {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            System.out.println("Usage: demo.CommentDemo <existing-idea-id> <existing-admin-id>");
            return;
        }

        int ideaId = Integer.parseInt(args[0]);
        int adminId = Integer.parseInt(args[1]);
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
