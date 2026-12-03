package com.ua.gadgetshop.review;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Відгук на гаджет — документ колекції "reviews" у MongoDB.
 * gadgetId — звичайне поле-посилання на рядок у PostgreSQL, а НЕ зовнішній ключ:
 * узгодженість (гаджет існує) перевіряє застосунок у ReviewServiceImpl.
 */
@Document("reviews")
public class Review {

    @Id
    private String id;

    @Indexed
    private Long gadgetId;

    private String author;
    private int rating;
    private String text;
    private List<String> pros = new ArrayList<>();
    private List<String> cons = new ArrayList<>();
    private Instant createdAt;

    /** Вкладені документи: відповіді зберігаються всередині відгуку, без окремої таблиці й JOIN. */
    private List<Reply> replies = new ArrayList<>();

    public Review() {
    }

    public Review(Long gadgetId, String author, int rating, String text,
                  List<String> pros, List<String> cons, Instant createdAt) {
        this.gadgetId = gadgetId;
        this.author = author;
        this.rating = rating;
        this.text = text;
        setPros(pros);
        setCons(cons);
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Long getGadgetId() { return gadgetId; }
    public void setGadgetId(Long gadgetId) { this.gadgetId = gadgetId; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public List<String> getPros() { return pros; }
    public void setPros(List<String> pros) { this.pros = pros == null ? new ArrayList<>() : new ArrayList<>(pros); }
    public List<String> getCons() { return cons; }
    public void setCons(List<String> cons) { this.cons = cons == null ? new ArrayList<>() : new ArrayList<>(cons); }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public List<Reply> getReplies() { return replies; }
    public void setReplies(List<Reply> replies) {
        this.replies = replies == null ? new ArrayList<>() : new ArrayList<>(replies);
    }

    /** Вкладений документ «відповідь на відгук». */
    public static class Reply {
        private String author;
        private String text;
        private Instant createdAt;

        public Reply() {
        }

        public Reply(String author, String text, Instant createdAt) {
            this.author = author;
            this.text = text;
            this.createdAt = createdAt;
        }

        public String getAuthor() { return author; }
        public void setAuthor(String author) { this.author = author; }
        public String getText() { return text; }
        public void setText(String text) { this.text = text; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    }
}
