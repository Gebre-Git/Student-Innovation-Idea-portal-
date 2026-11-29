package demo;

import dao.CommentDAO;
import model.Comment;

public class CommentDemo {
    public static void main(String[] args) {
        CommentDAO commentDAO = new CommentDAO();
        int ideaId = 1;
        int adminId = 2;

        System.out.println("Testing empty comment:");
        Comment emptyComment = new Comment(1, ideaId, adminId, "");
        commentDAO.saveComment(emptyComment);

        System.out.println("\nTesting valid comment:");
        Comment validComment = new Comment(1, ideaId, adminId, "Great idea! Please add more details.");
        commentDAO.saveComment(validComment);

        System.out.println("\nFetching comments for Idea " + ideaId + ":");
        for (Comment comment : commentDAO.getCommentsForIdea(ideaId)) {
            System.out.println("- " + comment.getCommentText() + " (Saved at: " + comment.getCreatedAt() + ")");
        }
    }
}
