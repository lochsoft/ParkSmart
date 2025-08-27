package com.lochana.parkingassistant;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class addReviews {
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    public addReviews(Context context) {
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
    }

    public void addReview(Context context, String docId, String reviewText, int rating) {
        try {
            Map<String, Object> review = new HashMap<>();
            review.put("reviewText", reviewText);
            review.put("rating", rating);
            review.put("userId", mAuth.getCurrentUser().getUid());
            review.put("userName", mAuth.getCurrentUser().getDisplayName());
            review.put("timestamp", FieldValue.serverTimestamp());

            db.collection("locations")
                    .document(docId) // <-- go to the specific location
                    .collection("reviews")
                    .add(review)
                    .addOnSuccessListener(documentReference -> {
                        Log.d("FirebaseHelper", "Review added with ID: " + documentReference.getId());
                        // Optionally show a toast or update UI
                        Toast.makeText(context, "Thank you for your review!", Toast.LENGTH_SHORT).show();
                        // Add points to user
                        db.collection("users")
                                .document(mAuth.getCurrentUser().getUid())
                                .update("points", FieldValue.increment(5));
                    })
                    .addOnFailureListener(e -> {
                        Log.w("FirebaseHelper", "Error adding review", e);
                        // Optionally show error message
                        Toast.makeText(context, "Error adding review", Toast.LENGTH_SHORT).show();
                    });
        } catch (Exception e) {
            Log.e("addReviews", "Error adding review", e);
            Toast.makeText(context, "Error adding review", Toast.LENGTH_SHORT).show();
        }
    }

    public void fetchReviews(Context context, String docId, ReviewsCallback ReviewsCallback) {
        try {
            db.collection("locations")
                    .document(docId)
                    .collection("reviews")
                    .orderBy("timestamp", Query.Direction.DESCENDING) // newest first
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        List<Review> reviewsList = new ArrayList<>();

                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                            Review review = document.toObject(Review.class);
                            reviewsList.add(review);
                        }
                        ReviewsCallback.onReviewsFetched(reviewsList);
                        Log.d("FirebaseHelper", "Reviews fetched successfully");
                        Log.d("reviews", reviewsList.toString());
                    })
                    .addOnFailureListener(e -> {
                        ReviewsCallback.onError(e);
                        Log.w("FirebaseHelper", "Error fetching reviews", e);
                        Toast.makeText(context, "Failed to load reviews", Toast.LENGTH_SHORT).show();
                    });
        } catch (Exception e) {
            Log.d("fetchReviews", "error " + e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public interface ReviewsCallback {
        void onReviewsFetched(List<Review> reviews);
        void onError(Exception e);
    }

    public void updateLocationRating(String docId) {
        try {
            db.collection("locations")
                    .document(docId)
                    .collection("reviews")
                    .get()
                    .addOnSuccessListener(queryDocumentSnapshots -> {
                        if (queryDocumentSnapshots.isEmpty()) {
                            Log.d("updateRating", "No reviews, keeping existing rating.");
                            return; // no reviews, do nothing
                        }

                        double totalRating = 0;
                        int count = 0;

                        for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                            Double rating = doc.getDouble("rating");
                            if (rating != null) {
                                totalRating += rating;
                                count++;
                            }
                        }

                        if (count > 0) {
                            double averageRating = totalRating / count;
                            // Update location rating
                            db.collection("locations")
                                    .document(docId)
                                    .update("rating", averageRating)
                                    .addOnSuccessListener(aVoid -> Log.d("updateRating", "Rating updated to: " + averageRating))
                                    .addOnFailureListener(e -> Log.w("updateRating", "Failed to update rating", e));
                        }
                    })
                    .addOnFailureListener(e -> Log.w("updateRating", "Failed to fetch reviews", e));
        } catch (Exception e) {
            Log.e("updateRating", "Error updating rating", e);
        }
    }

}
