import dao.CommentDAO;
import database.DatabaseConnection;
import gui.PortalApp;
import javafx.application.Application;
import model.Comment;

public class Main {
    public static void main(String[] args) {
        try {
            DatabaseConnection.initialize();
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }
        Application.launch(PortalApp.class, args);
        System.out.println("Testing Eliora's Functionalities...\n");

        CommentDAO commentDAO = new CommentDAO();

        System.out.println("Testing empty comment:");
        Comment badComment = new Comment(1, 1, 2, "");
        commentDAO.saveComment(badComment);

        System.out.println("\nTesting valid comment:");
        Comment goodComment = new Comment(1, 1, 2, "Great idea! Please add more details.");
        commentDAO.saveComment(goodComment);

        System.out.println("\nFetching comments for Idea 1:");
        for (Comment c : commentDAO.getCommentsForIdea(1)) {
            System.out.println("- " + c.getCommentText() + " (Saved at: " + c.getCreatedAt() + ")");
        }
    }
}
