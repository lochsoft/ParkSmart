// display markers on the map view for the locations fetched from firebase, info window, delete. edit places

package com.lochana.parkingassistant;

import static java.security.AccessController.getContext;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;

import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Overlay;

import com.cloudinary.android.MediaManager;
import com.cloudinary.utils.ObjectUtils;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.firestore.FirebaseFirestore;
import com.lochana.parkingassistant.ui.dashboard.DashboardFragment;
import com.lochana.parkingassistant.ui.home.HomeFragment;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class LocationOverlayManager {
    private final MapView mapView;
    private final Context context;
    private final LocationHelper locationHelper;
    private final GeoPoint selectedDestination;
    private final addNewLocation addNewLocation;
    private HomeFragment homeFragment;
    private DashboardFragment dashboardFragment;
    private Marker newParkingMarker;
    private ParkingLocationHelper parkingLocationHelper;
    private ExistingParkingData selectedPoint;
    TextView addedBy, lastUpdatedBy;
    private ProgressBar progressBar2;
    private TextView availabilityView, ratingCount, overalRating;
    private Button reviewSubmitBtn, seeMoreBtn;
    private EditText reviewTxt;
    private RatingBar reviewRratingBar;
    private RecyclerView recyclerView;
    private ReviewsAdapter reviewsAdapter;
    private InfoBanner infoBanner;

    public LocationOverlayManager(Context context, MapView mapView, LocationHelper locationHelper, GeoPoint selectedDestination, com.lochana.parkingassistant.addNewLocation addNewLocation, HomeFragment homeFragment, ParkingLocationHelper parkingLocationHelper) {
        this.context = context;
        this.mapView = mapView;
        this.locationHelper = locationHelper;
        this.selectedDestination = selectedDestination;
        this.addNewLocation = addNewLocation;
        this.homeFragment = homeFragment;
        this.parkingLocationHelper = parkingLocationHelper;
    }

    /**
     * Adds multiple markers to the map for the given list of locations.
     */
    public void addLocationMarkers(List<Location> locations) {
        clearExistingMarkers();

        for (Location location : locations) {
            GeoPoint point = new GeoPoint(location.getLatitude(), location.getLongitude());
            String availability = location.getAvailability();
            addMarker(point, location, availability);
        }

        mapView.invalidate(); // Refresh the map to display markers
    }

    /**
     * Clears existing markers before adding new ones.
     */
    private void clearExistingMarkers() {
        List<Overlay> overlays = mapView.getOverlays();
        overlays.removeIf(overlay -> overlay instanceof Marker);
    }

    /**
     * Adds a single marker at the specified location.
     */
    private void addMarker(GeoPoint point, Location location, String availability) {
        try {
            Marker marker = new Marker(mapView);
            marker.setPosition(point);
            marker.setTitle(location.getName());
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

            Drawable icon = ContextCompat.getDrawable(context, R.drawable.parking_sign);
            //marker.setIcon(icon);

            Drawable icon_plenty_of_space = ContextCompat.getDrawable(context, R.drawable.plenty_of_space);
            Drawable icon_limited_space = ContextCompat.getDrawable(context, R.drawable.low_space);
            Drawable icon_no_space = ContextCompat.getDrawable(context, R.drawable.no_spaces_available);
            Drawable icon_unknown_space = ContextCompat.getDrawable(context, R.drawable.unknown_availability);
            Drawable icon_privet = ContextCompat.getDrawable(context, R.drawable.privet_parking);

            if (Objects.equals(availability, "Plenty of Space")) {
                marker.setIcon(icon_plenty_of_space);
            } else if (Objects.equals(availability, "Limited Space")) {
                marker.setIcon(icon_limited_space);
            }else if (Objects.equals(availability, "No Space")) {
                marker.setIcon(icon_no_space);
            }else if (Objects.equals(availability, "Unknown Availability")) {
                marker.setIcon(icon_unknown_space);
            }else{
                marker.setIcon(icon);
            }
            if (location.getType()){
                marker.setIcon(icon_privet);
            }

            // Pass both marker and location
            marker.setOnMarkerClickListener((clickedMarker, vw) -> {
                showParkingBottomSheet(location, clickedMarker);
                return true;
            });

            mapView.getOverlays().add(marker);
        } catch (Exception e) {
            Log.d("addMarker", "location overlay manager error " + e.getMessage());
        }
    }

    private void showParkingBottomSheet(Location location, Marker marker) {
        try{
        GeoPoint geoPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
        mapView.getController().animateTo(geoPoint);
        mapView.getController().setZoom(20.0);

        infoBanner = new InfoBanner(R.layout.info_banner, mapView);
        //marker.setInfoWindow(new InfoBanner(R.layout.info_banner, mapView));
        marker.setInfoWindow(infoBanner);
        mapView.getOverlays().add(marker);

        marker.showInfoWindow();
        View bottomSheetView = LayoutInflater.from(context).inflate(R.layout.custom_info_window, null);
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(context, R.style.CustomBottomSheetDialogTheme);
        bottomSheetDialog.setContentView(bottomSheetView);

        // Get the internal bottom sheet view and apply behavior
//        View bottomSheet = bottomSheetDialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
//        if (bottomSheet != null) {
//            BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
//            // Enable half-expanded state
//            behavior.setHalfExpandedRatio(0.4f); // 30% of screen height for minimized state
//            behavior.setState(BottomSheetBehavior.STATE_DRAGGING); // Start
//            //behavior.setPeekHeight(200); // Peek height in pixels (adjust as needed)
//            behavior.setHideable(true); // Allow full collapse
//            behavior.setFitToContents(true); // Adjust height to content
//        }

        TextView title = bottomSheetView.findViewById(R.id.info_window_title);
        availabilityView = bottomSheetView.findViewById(R.id.info_window_availability);
        TextView priceView = bottomSheetView.findViewById(R.id.info_window_price);
        Button navigateButton = bottomSheetView.findViewById(R.id.button4);
        Button deleteButton = bottomSheetView.findViewById(R.id.button);
        RatingBar ratingBar = bottomSheetView.findViewById(R.id.ratingBar2);
        Button editButton = bottomSheetView.findViewById(R.id.button3);
        TextView description = bottomSheetView.findViewById(R.id.textView3);
        Button saveButton = bottomSheetView.findViewById(R.id.button2);
        TextView private_indicator = bottomSheetView.findViewById(R.id.private_parking_indicator);
        addedBy = bottomSheetView.findViewById(R.id.addedBy);
        lastUpdatedBy = bottomSheetView.findViewById(R.id.updatedBy);
        progressBar2 = bottomSheetView.findViewById(R.id.progressBar2);
        reviewSubmitBtn = bottomSheetView.findViewById(R.id.submitReviewBtn);
        reviewTxt = bottomSheetView.findViewById(R.id.reviewTxt);
        reviewRratingBar = bottomSheetView.findViewById(R.id.reviewStar);
        recyclerView = bottomSheetView.findViewById(R.id.reviewsRecyclerView);
        seeMoreBtn = bottomSheetView.findViewById(R.id.seeMoreBtn2);
        ratingCount = bottomSheetView.findViewById(R.id.reviewCountTxt);
        overalRating = bottomSheetView.findViewById(R.id.OverallRating);

            // setting data to existing data class
        selectedPoint = new ExistingParkingData(location.getName(), location.getLatitude(), location.getLongitude(),
                location.getAvailability(), location.getPrice(), location.getRating(), location.getDescription(),
                location.getDocumentid(), location.getType(), location.getNickName(), location.getImgUrl(), location.getLastUpdatedBy());

        /// setting informations of locations ///
        title.setText(location.getName());
        // set availability
        availabilityTxt(location, location.getAvailability());
        priceView.setText(location.getPrice());

        ratingBar.setRating(location.getRating());
        @SuppressLint("DefaultLocale") String overallRatingTxt = String.format("%.1f", (double) location.getRating());
        overalRating.setText(overallRatingTxt);

        description.setText(location.getDescription());
        String userTxt = "Added By : " + location.getNickName();
        if (location.getNickName() == null){
            userTxt = "Added By : Anonymous User";
        }
        addedBy.setText(userTxt);

        String updatedUserTxt = "Last Updated By : " + location.getLastUpdatedBy();
        if (location.getLastUpdatedBy() == null){
            updatedUserTxt = "Last Updated By : Anonymous User";
        }
        lastUpdatedBy.setText(updatedUserTxt);

        //// get img url
        String imgUrl = location.getImgUrl();

        if (location.getType()){
            private_indicator.setVisibility(View.VISIBLE);
            // hide delete button if a privet park
            deleteButton.setVisibility(View.GONE);
        }

        navigateButton.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
            GeoPoint userLocation = locationHelper.getUserLocation();
            GeoPoint destination = new GeoPoint(location.getLatitude(), location.getLongitude());
            NavigationHelper.navigateToSelectedLocation(this.context, userLocation, destination);
        });

        // location deleting option
        deleteButton.setOnClickListener(v -> {
            try {
                deleteLocationFromFirestore(location.getDocumentid(), marker);
                bottomSheetDialog.dismiss(); // close the bottom sheet after deletion
            } catch (Exception e) {
                Log.d("deleteLocations", "error " + e.getMessage());
                //deleteLocationFromFirestore(null, marker);
            }
        });

        editButton.setOnClickListener(v -> {
            editLocations(selectedDestination);
            bottomSheetDialog.dismiss(); // close the bottom sheet after deletion
        });

        availabilityView.setOnClickListener(v -> {
            editLocations(selectedDestination);
            bottomSheetDialog.dismiss(); // close the bottom sheet after deletion
        });

        saveButton.setOnClickListener(v -> {
            saveParkingLocation(location);
            bottomSheetDialog.dismiss();
        });

        progressBar2.setVisibility(View.VISIBLE);
        RecyclerView imageRecyclerView = bottomSheetView.findViewById(R.id.imageRecyclerView);
        imageRecyclerView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));

        List<Object> imageUrls = Collections.singletonList(imgUrl);

        ImageAdapter imageAdapter = new ImageAdapter(context, imageUrls);
        imageRecyclerView.setAdapter(imageAdapter);
        progressBar2.setVisibility(View.GONE);
        // Close info window when bottom sheet is dismissed

        // review btn call
        reviewSubmitBtn.setOnClickListener(view -> addReviews(location.getDocumentid(), reviewTxt.getText().toString(), (int) reviewRratingBar.getRating()));

        // fetch reviews
        fetchReviews(location.getDocumentid());

        bottomSheetDialog.show();
        } catch (Exception e) {
            Log.d("showParkingBottomSheet", "error " + e.getMessage());
        }
    }

    /// add reviews method
    private void addReviews(String docID, String reviewText, int rating){
        try {
            if (reviewText.isEmpty()){
                Toast.makeText(context, "Review cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }else if (rating == 0){
                Toast.makeText(context, "Rating cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }
            addReviews addReviews = new addReviews(context);
            addReviews.addReview(context, docID, reviewText, rating);
            // clear review box
            reviewTxt.setText("");
            reviewRratingBar.setRating(0);
            // update rating
            addReviews.updateLocationRating(docID);

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void fetchReviews(String docID){
        try{
            //ReviewsAdapter reviewsAdapter = new ReviewsAdapter(context);
            addReviews addReviews = new addReviews(context);
            addReviews.fetchReviews(context, docID, new com.lochana.parkingassistant.addReviews.ReviewsCallback() {
                @Override
                public void onReviewsFetched(List<Review> reviews) {
                    Log.d("fetchReviews", "reviews " + reviews);
                    recyclerView.setLayoutManager(new LinearLayoutManager(context));
                    reviewsAdapter = new ReviewsAdapter(context);
                    recyclerView.setAdapter(reviewsAdapter);
                    reviewsAdapter.updateList(reviews);

                    String ratingCountTxt = "(" + reviews.size() + ")";
                    ratingCount.setText(ratingCountTxt);

                    // Show “See More” button only if there are more than 2 reviews
                    seeMoreBtn.setVisibility(reviews.size() > 2 ? View.VISIBLE : View.GONE);
                    seeMoreBtn.setOnClickListener(v -> {
                        boolean more = reviewsAdapter.loadNextPage();
                        if (!more) {
                            seeMoreBtn.setVisibility(View.GONE); // hide if no more reviews
                        }
                    });
                }

                @Override
                public void onError(Exception e) {
                    Toast.makeText(context, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            Toast.makeText(context, "Error fetching reviews", Toast.LENGTH_SHORT).show();
            Log.d("fetchReviews", "error " + e.getMessage());
        }
    }

    private void availabilityTxt(Location location, String availability){
        availabilityView.setText(availability);
        switch (availability) {
            case "Plenty of Space" -> availabilityView.setTextColor(Color.parseColor("#ff669900"));
            case "Limited Space" -> availabilityView.setTextColor(Color.parseColor("#FF8800"));
            case "No Space" -> availabilityView.setTextColor(Color.RED);
            case "Unknown Availability" -> availabilityView.setTextColor(Color.GRAY);
        }
    }
    private void saveParkingLocation(Location location){
        try {
            ParkingData data = new ParkingData(
                    location.getDocumentid(),
                    location.getName(),
                    location.getLatitude(),
                    location.getLongitude(),
                    location.getAvailability(),
                    location.getPrice(),
                    location.getRating(),
                    location.getDescription()
            );

            AppDatabase.getInstance(context).parkingDataDao().insert(data);
            Toast.makeText(context, "Location Saved", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.d("saveParkingLocation", "error " + e.getMessage());
        }
    }

    private void deleteLocationFromFirestore(String documentId, Marker marker) {
        try {
            new androidx.appcompat.app.AlertDialog.Builder(context)
                    .setTitle("Confirm Location deletion")
                    .setMessage("Are you sure you want to delete this location?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                            FirebaseFirestore db = FirebaseFirestore.getInstance();

                            //delete image from cloudinary
                            db.collection("locations").document(documentId).get()
                                .addOnSuccessListener(documentSnapshot -> {
                                    if (documentSnapshot.exists()) {
                                        String imgUrl = documentSnapshot.getString("imgUrl");
                                        if (imgUrl != null && !imgUrl.isEmpty()) {
                                            deleteImageFromCloudinary(imgUrl);
                                        }
                                    }
                                });

                            db.collection("locations").document(documentId)
                                    .delete()
                                    .addOnSuccessListener(aVoid -> {
                                        Toast.makeText(context, "Location Deleted", Toast.LENGTH_SHORT).show();
                                        mapView.getOverlays().remove(marker);
                                        mapView.invalidate();
                                    })
                                    .addOnFailureListener(e -> {
                                        Toast.makeText(context, "Error deleting", Toast.LENGTH_SHORT).show();
                                    });
                            marker.closeInfoWindow();
                            HomeFragment homeFragment = parkingLocationHelper.getHomeFragment();
                            if (homeFragment != null) {
                                homeFragment.fetchLocations();
                            }
                    })
                    .setNegativeButton("No", (dialog, which) -> {
                        dialog.dismiss(); // Close the dialog
                    })
                    .show();
        } catch (Exception e) {
            Log.d("deleteLocations","error " + e.getMessage());
        }
    }

    private void deleteImageFromCloudinary(String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty()) return;

        try {
            // Extract the last segment of the URL (filename without extension)
            String filename = imageUrl.substring(imageUrl.lastIndexOf("/") + 1); // e.g., "ieuzczmzkennbjlajenm.jpg"
            String publicId = filename.contains(".") ? filename.substring(0, filename.lastIndexOf('.')) : filename;
            Log.d("publicID" ,"public ID " + publicId);

            // Delete using Cloudinary MediaManager
            new Thread(() -> {
                try {
                    MediaManager.get().getCloudinary().uploader()
                            .destroy(publicId, ObjectUtils.emptyMap());
                    Log.d("CloudinaryDelete", "Deleted image: " + publicId);
                } catch (Exception e) {
                    Log.e("CloudinaryDelete", "Error deleting image: " + e.getMessage());
                }
            }).start();

        } catch (Exception e) {
            Log.e("CloudinaryDelete", "Exception: " + e.getMessage());
        }
    }

    private void editLocations(GeoPoint point){
        try {
            NewParkingDetailsBottomSheet bottomSheet = new NewParkingDetailsBottomSheet(
                    context, point, addNewLocation, mapView, newParkingMarker, parkingLocationHelper, selectedPoint);
            bottomSheet.show(((HomeFragment) homeFragment).getChildFragmentManager(), "ParkingDetailsBottomSheet");
            Log.d("edit Locations", "passed");

        } catch (Exception e) {
            Log.d("edit Locations", "error "+e.getMessage());
        }
    }
}