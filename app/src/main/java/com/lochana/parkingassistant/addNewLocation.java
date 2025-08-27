package com.lochana.parkingassistant;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class addNewLocation {

    private FirebaseFirestore db;
    private AppDatabase localDb;
    private FirebaseAuth mAuth;

    public addNewLocation(Context context) {
        db = FirebaseFirestore.getInstance();
        localDb = AppDatabase.getInstance(context);
        mAuth = FirebaseAuth.getInstance();
    }

    public void addNewLocation(String name, double latitude, double longitude, String availability, double price,
                               Integer rating, String description, @Nullable String documentId, boolean type, String imgUrl) {
        // if a private parking
        if (type){
            ParkingLocationEntity location = new ParkingLocationEntity(
                    name,
                    latitude,
                    longitude,
                    availability,
                    price,
                    rating,
                    description
            );

            localDb.parkingLocationDao().insert(location);
            Log.d("LocalSave", "Saved location locally: " + name);
        }
        else {
            try {
                // Create a new document with a generated ID
                Log.d("FirebaseHelper", "Adding new location with name: " + name);
                Map<String, Object> location = new HashMap<>();
                location.put("name", name);
                location.put("latitude", latitude);
                location.put("longitude", longitude);
                location.put("availability", availability);
                location.put("price", price);
                location.put("rating", rating);
                location.put("description", description);
                location.put("imgUrl", imgUrl);

                if (documentId == null) {
                    // Add a new document with a generated ID
                    String currentUserId = mAuth.getCurrentUser().getUid();
                    String currentUserName = mAuth.getCurrentUser().getDisplayName();
                    location.put("user", currentUserId);
                    location.put("addedUserName", currentUserName);
                    location.put("lastUpdatedBy", currentUserName);

                    db.collection("locations")
                            .add(location)
                            .addOnSuccessListener(documentReference -> {
                                Log.d("FirebaseHelper", "DocumentSnapshot added with ID: " + documentReference.getId());
                                // Optionally handle successful addition (e.g., show a toast)
                                // add points to user
                                db.collection("users")
                                        .document(currentUserId)
                                        .update("points", FieldValue.increment(10));
                            })
                            .addOnFailureListener(e -> {
                                Log.w("FirebaseHelper", "Error adding document", e);
                                // Optionally handle failure (e.g., show an error message)
                            });
                } else {
                    // updating a location
                    Log.d("FirebaseHelper", "Updating document with ID: " + documentId);
                    location.put("lastUpdatedBy", mAuth.getCurrentUser().getDisplayName());

                    // add points to user
                    checkUpdatedData(location, db, documentId, isSame -> {
                        if (isSame) {
                            Log.d("App", "No changes → skip points");
                        } else {
                            Log.d("App", "Changes detected → update + add points");
                            // your update + points increment logic here
                            db.collection("users")
                                    .document(mAuth.getCurrentUser().getUid())
                                    .update("points", FieldValue.increment(5));

                            db.collection("locations")
                                    .document(documentId)
                                    .update(location)
                                    .addOnSuccessListener(aVoid -> {
                                        Log.d("FirebaseHelper", "Document updated successfully");
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.w("FirebaseHelper", "Error updating document", e);
                                    });
                        }
                    });
                }
            } catch (Exception e) {
                Log.e("addNewLocation", "Error adding new location", e);
            }
        }
    }

    private Map<String, Object> normalizeData(Map<String, Object> data) {
        Map<String, Object> normalized = new HashMap<>();

        for (Map.Entry<String, Object> entry : data.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();

            if ("lastUpdatedBy".equals(key)) continue; // ignore this field
            if ("userName".equals(key)) continue; // ignore this field
            if ("user".equals(key)) continue; // ignore this field

            if (value == null) continue; // Firestore may skip nulls

            // Convert all numbers to Double
            if (value instanceof Number) {
                normalized.put(key, ((Number) value).doubleValue());
            } else {
                normalized.put(key, value);
            }
        }

        return normalized;
    }

    public void checkUpdatedData(Map<String, Object> location, FirebaseFirestore db,
                                 String documentId, DataCheckCallback callback) {

        db.collection("locations")
                .document(documentId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Map<String, Object> existingData = documentSnapshot.getData();

                        if (existingData != null) {

                            Map<String, Object> newData = normalizeData(location);
                            Map<String, Object> oldData = normalizeData(existingData);

                            Log.d("FirebaseHelper", "newDataL: " + newData);
                            Log.d("FirebaseHelper", "oldDataL: " + oldData);

                            boolean isSame = oldData.equals(newData);

                            Log.d("FirebaseHelper", "Comparison result DataL: " + isSame);
                            callback.onResult(isSame); // return result through callback
                        } else {
                            callback.onResult(false);
                        }
                    } else {
                        Log.d("FirebaseHelper", "No such document!");
                        callback.onResult(false);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w("FirebaseHelper", "Failed to fetch document", e);
                    callback.onResult(false);
                });
    }

    public interface DataCheckCallback {
        void onResult(boolean isSame);
    }

}
