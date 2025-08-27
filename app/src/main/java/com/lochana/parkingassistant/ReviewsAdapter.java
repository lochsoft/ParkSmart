package com.lochana.parkingassistant;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ReviewsAdapter extends RecyclerView.Adapter<ReviewsAdapter.ReviewViewHolder> {

    private List<Review> reviewsList = new ArrayList<>();
    private Context context;
    private List<Review> visibleReviews = new ArrayList<>();
    private int maxVisible = 3; // initially show 2 reviews
    private int currentIndex = 0;

    public ReviewsAdapter(Context context) {
        this.context = context;
    }

    public void updateList(List<Review> newReviews) {
        reviewsList.clear();
        reviewsList.addAll(newReviews);
        // Set initial visible reviews
        visibleReviews.clear();
        currentIndex = Math.min(maxVisible, reviewsList.size());
        visibleReviews.addAll(reviewsList.subList(0, currentIndex));

        notifyDataSetChanged();
    }

    public boolean loadNextPage() {
        if (currentIndex >= reviewsList.size()) return false; // no more reviews

        int nextIndex = Math.min(currentIndex + 5, reviewsList.size()); // next 5 reviews
        visibleReviews.addAll(reviewsList.subList(currentIndex, nextIndex));
        currentIndex = nextIndex;
        notifyDataSetChanged();
        return currentIndex < reviewsList.size(); // return true if more reviews exist
    }

    public void showAllReviews() {
        visibleReviews.clear();
        visibleReviews.addAll(reviewsList);
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return visibleReviews.size();
    }

    @NonNull
    @Override
    public ReviewViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.review_item, parent, false);
        return new ReviewViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReviewViewHolder holder, int position) {
        Review review = reviewsList.get(position);
        holder.userName.setText(review.getUserName());
        holder.reviewText.setText(review.getReviewText());
        holder.ratingBar.setRating(review.getRating());
        holder.date.setText(review.getTimestamp().toString());

        Log.d("reviewTxt", "reviewTxt " + review.getReviewText());
    }

//    @Override
//    public int getItemCount() {
//        return reviewsList.size();
//    }

    static class ReviewViewHolder extends RecyclerView.ViewHolder {
        TextView userName, reviewText, date;
        RatingBar ratingBar;
        public ReviewViewHolder(@NonNull View itemView) {
            super(itemView);
            userName = itemView.findViewById(R.id.reviewerName);
            reviewText = itemView.findViewById(R.id.reviewText);
            ratingBar = itemView.findViewById(R.id.reviewRating);
            date = itemView.findViewById(R.id.reviewDate);
        }
    }
}