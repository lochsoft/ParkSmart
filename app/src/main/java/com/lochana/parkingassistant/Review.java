package com.lochana.parkingassistant;

import java.util.Date;

public class Review {
    private String reviewText;
    private int rating;
    private String userId;
    private String userName;
    private Date timestamp;

    // Empty constructor for Firestore
    public Review() {}

    public Review(String reviewText, int rating, String userId, String userName, Date timestamp) {
        this.reviewText = reviewText;
        this.rating = rating;
        this.userId = userId;
        this.userName = userName;
        this.timestamp = timestamp;
    }

    // Getters
    public String getReviewText() { return reviewText; }
    public int getRating() { return rating; }
    public String getUserId() { return userId; }
    public String getUserName() { return userName; }
    public Date getTimestamp() { return timestamp; }
}
