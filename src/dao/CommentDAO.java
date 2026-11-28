package dao;

import model.Comment;
import java.util.ArrayList;
import java.util.List;

public class CommentDAO {
    private static List<Comment> commentDatabase = new ArrayList<>();

    public boolean saveComment(Comment comment) {
        if (comment.isValid()) {
            commentDatabase.add(comment);
            System.out.println("Success: Comment saved to system!");
            return true;
        } else {
            System.out.println("Error: Comment cannot be empty.");
            return false;
        }
    }

    public List<Comment> getCommentsForIdea(int ideaId) {
        List<Comment> result = new ArrayList<>();
        for (Comment c : commentDatabase) {
            if (c.getIdeaId() == ideaId) {
                result.add(c);
            }
        }
        return result;
    }
}