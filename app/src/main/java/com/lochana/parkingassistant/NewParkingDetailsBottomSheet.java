// show the bottom sheet for adding new parking location
package com.lochana.parkingassistant;

import static android.app.Activity.RESULT_OK;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.FileProvider;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.lochana.parkingassistant.ui.home.HomeFragment;

import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import androidx.core.content.ContextCompat;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.Manifest;
import android.content.pm.PackageManager;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import java.util.Map;
import java.util.Objects;

public class NewParkingDetailsBottomSheet extends BottomSheetDialogFragment {

    private Context context;
    private GeoPoint selectedPoint;
    private addNewLocation addNewLocation;
    private MapView mapView;
    private Marker newParkingMarker;
    private ParkingLocationHelper parkingLocationHelper; // To access cancelAddingParking and HomeFragment
    private ExistingParkingData existingPoint;
    EditText editTextParkingName;
    EditText editTextAvailability;
    EditText priceTxt;
    private Button buttonSave, buttonCancel;
    private ImageButton cameraBtn, selectBtn;
    RatingBar ratingBar;
    private EditText description;
    private RadioGroup availabilityRadioGroup;
    private SwitchCompat privateSwitch;
    private static final int PICK_IMAGE_REQUEST = 1;
    private static final int CAPTURE_IMAGE_REQUEST = 2;
    private Uri imageUri;
    private ImageView imageView;
    private String imgUrl;
    private String descriptionText;
    private String availability = "";
    private Double price;
    private Integer rating;
    private ProgressBar uploadProgressBar; // ProgressBar for upload
    private View overlayView; // Overlay to block interaction
    private RecyclerView imageRecyclerView;
    private ImageAdapter imageAdapter;
    private boolean isImageCleared = false;

    public interface OnUploadComplete {
        void onSuccess(String url);
        void onError(String error);
    }

    public NewParkingDetailsBottomSheet(Context context, GeoPoint point, addNewLocation addNewLocation,
                                        MapView mapView, Marker newParkingMarker, ParkingLocationHelper parkingLocationHelper, ExistingParkingData existingPoint) {
        this.context = context;
        this.selectedPoint = point;
        this.addNewLocation = addNewLocation;
        this.mapView = mapView;
        this.newParkingMarker = newParkingMarker;
        this.parkingLocationHelper = parkingLocationHelper;
        this.existingPoint = existingPoint;
    }

    // ActivityResultLauncher for gallery image selection
    private ActivityResultLauncher<Intent> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    imageUri = result.getData().getData();
                    if (imageUri != null) {
                        imageAdapter.setImage(imageUri);
                        ImageButton clearImgBtn = getView().findViewById(R.id.img_clear_btn);
                        clearImgBtn.setVisibility(View.VISIBLE);
                        Log.d("GallerySelection", "Selected image URI: " + imageUri.toString());
                    } else {
                        Toast.makeText(context, "Failed to retrieve image", Toast.LENGTH_SHORT).show();
                    }
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.add_new_parking_bottom_sheet, container, false);
        editTextParkingName = view.findViewById(R.id.userNameTxt);
        buttonSave = view.findViewById(R.id.buttonSave);
        buttonCancel = view.findViewById(R.id.buttonCancel);
        //editTextAvailability = view.findViewById(R.id.editTextParkingName2);
        priceTxt = view.findViewById(R.id.passwordTxt);
        ratingBar = view.findViewById(R.id.ratingBar);
        description = view.findViewById(R.id.parkingDescription);
        String documentId = existingPoint != null ? existingPoint.getDocumentId() : null;
        availabilityRadioGroup = view.findViewById(R.id.availability_radio_group);
        privateSwitch= view.findViewById(R.id.private_switch);
        cameraBtn = view.findViewById(R.id.camera_btn);
        selectBtn = view.findViewById(R.id.select_btn);
        imageView = view.findViewById(R.id.imageView4);
        ImageButton clearImgBtn = view.findViewById(R.id.img_clear_btn);
        ratingBar.setIsIndicator(false);

        imageRecyclerView = view.findViewById(R.id.imageRecyclerView2);
        imageRecyclerView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
        imageAdapter = new ImageAdapter(context, null); // Start with empty list
        imageRecyclerView.setAdapter(imageAdapter);

        // If editing, populate existing data
        try {
            if (existingPoint != null) {
                editTextParkingName.setText(existingPoint.getName());
                //editTextAvailability.setText(existingPoint.getAvailability());
                priceTxt.setText(String.valueOf(existingPoint.getPrice()));
                ratingBar.setRating(existingPoint.getRating());
                description.setText(existingPoint.getDescription());
                buttonSave.setText("Update");
                selectedPoint = new GeoPoint(existingPoint.getLatitude(), existingPoint.getLongitude());
                //privateSwitch.setChecked(existingPoint.getType());
                privateSwitch.setVisibility(View.GONE);
                ratingBar.setIsIndicator(true);
                clearImgBtn.setVisibility(View.VISIBLE);
                imgUrl = existingPoint.getImgUrl();
                imageAdapter.setImage(imgUrl); // Load existing image URL into RecyclerView

                String valueToSelect = existingPoint.getAvailability();
                for (int i = 0; i < availabilityRadioGroup.getChildCount(); i++) {
                    View child = availabilityRadioGroup.getChildAt(i);
                    if (child instanceof RadioButton) {
                        RadioButton radioButton = (RadioButton) child;
                        if (radioButton.getText().toString().equalsIgnoreCase(valueToSelect)) {
                            radioButton.setChecked(true);
                            break;
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.d("existing point new parking bottom sheet", "error " + e.getMessage());
        }

        clearImgBtn.setOnClickListener(v -> {
            new AlertDialog.Builder(v.getContext())
                    .setTitle("Clear Image")
                    .setMessage("Are you sure you want to remove the image?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                        // Clear image logic
                        imageAdapter.clearImages();
                        imageView.setImageURI(null);
                        imageUri = null;
                        imgUrl = null;
                        isImageCleared = true;
                        clearImgBtn.setVisibility(View.GONE);
                    })
                    .setNegativeButton("No", (dialog, which) -> {
                        dialog.dismiss(); // Just close the dialog
                    })
                    .show();
        });

        /// save logic
        buttonSave.setOnClickListener(v -> {
            boolean isPrivate = privateSwitch.isChecked();
            try {
                Log.d("savefunc", "passes save func");
                String name = editTextParkingName.getText().toString().trim();
                //String availability = editTextAvailability.getText().toString().trim();
                String priceText = this.priceTxt.getText().toString().trim();
                float ratingValue = ratingBar.getRating();
                descriptionText = description.getText().toString().trim();
                uploadProgressBar = view.findViewById(R.id.upload_progress_bar); // Initialize ProgressBar
                overlayView = view.findViewById(R.id.overlay_view); // Initialize overlay View

                int selectedId = availabilityRadioGroup.getCheckedRadioButtonId();
                if (selectedId != -1) {
                    RadioButton selectedRadioButton = view.findViewById(selectedId);
                    availability = selectedRadioButton.getText().toString();
                    //Toast.makeText(context, "Selected: " + availability, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(context, "Select availability!", Toast.LENGTH_SHORT).show();
                    return;
                }

                price = null;
                rating = null;

                try {
                    if (!priceText.isEmpty()) {
                        price = Double.parseDouble(priceText);
                    }
                } catch (NumberFormatException e) {
                    //price = null;
                    Toast.makeText(context, "Price should be a Number!", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (ratingValue > 0) {
                    rating = (int) ratingValue;
                }

                if (!name.isEmpty() && !availability.isEmpty() && rating != null) {
                    if (price == null){
                        price = 0.0;
                    }
                    if (descriptionText.isEmpty()){
                        descriptionText = "No description";
                    }

                    // Show overlay and progress bar before upload
                    overlayView.setVisibility(View.VISIBLE);
                    uploadProgressBar.setVisibility(View.VISIBLE);
                    // Proceed with upload, then save
                    saveImageToCloudinary(imageUri, new OnUploadComplete() {
                        @Override
                        public void onSuccess(String url) {
                            if (Objects.equals(url, "") || (url == null)){
                                if (isImageCleared || existingPoint == null) {
                                    url = "";
                                } else {
                                    url = existingPoint.getImgUrl();
                                }
                            }
                            // All inputs are valid, proceed to add/update location with URL
                            Log.d("updateLocationTest", name + " " + selectedPoint.getLatitude() + " " + selectedPoint.getLongitude() + " " + availability + " " + price + " " + rating + " " + descriptionText + " " + documentId + " " + url);
                            addNewLocation.addNewLocation(name, selectedPoint.getLatitude(), selectedPoint.getLongitude(),
                                    availability, price, rating, descriptionText, documentId, isPrivate, url);

                            if (existingPoint == null) {
                                parkingLocationHelper.setAddingParking(false);
                                newParkingMarker.remove(mapView);
                                mapView.invalidate();
                                Toast.makeText(context, "Parking location added", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(context, "Parking location updated", Toast.LENGTH_SHORT).show();
                            }
                            HomeFragment homeFragment = parkingLocationHelper.getHomeFragment();
                            if (homeFragment != null) {
                                homeFragment.fetchLocations();
                            }
                            dismiss();  // Dismiss after success
                        }

                        @Override
                        public void onError(String error) {
                            Toast.makeText(context, "Image upload failed: " + error, Toast.LENGTH_SHORT).show();
                            Log.d("error", "error on upload " + error);
                            // Optional: Proceed without image URL if desired
                            // addNewLocation.addNewLocation(name, ..., "");  // Or abort
                            overlayView.setVisibility(View.GONE);
                            uploadProgressBar.setVisibility(View.GONE);
                        }
                    });

                } else {
                    Toast.makeText(context, "Please fill all the fields", Toast.LENGTH_SHORT).show();
                    overlayView.setVisibility(View.GONE);
                    uploadProgressBar.setVisibility(View.GONE);
                }
            } catch (Exception e) {
                Toast.makeText(context, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                Log.d("UpdateError", "error " + e.getMessage());
                overlayView.setVisibility(View.GONE);
                uploadProgressBar.setVisibility(View.GONE);
            }
        });

        buttonCancel.setOnClickListener(v -> {
            try {
                if (existingPoint == null) {
                    parkingLocationHelper.setAddingParking(false); // Update the flag in the helper
                    newParkingMarker.remove(mapView);
                }
                mapView.invalidate();
                dismiss(); // Dismiss the bottom sheet
            } catch (Exception e) {
                Log.d("cancelBtn","error" + e.getMessage());
            }
        });

        cameraBtn.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(requireActivity(),
                        new String[]{Manifest.permission.CAMERA}, 100);
            } else {
                openCamera(); // your method with intent + createImageFile()
            }
        });

        selectBtn.setOnClickListener(v -> {
            String permission = android.os.Build.VERSION.SDK_INT >= 33 ?
                    Manifest.permission.READ_MEDIA_IMAGES :
                    Manifest.permission.READ_EXTERNAL_STORAGE;
            if (ContextCompat.checkSelfPermission(requireContext(), permission)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(requireActivity(),
                        new String[]{permission}, 101);
            } else {
                Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                galleryLauncher.launch(intent);
            }
        });

        return view;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(requireContext(), "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == 101) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                galleryLauncher.launch(intent);
            } else {
                Toast.makeText(requireContext(), "Storage permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    public void openCamera() {
        Toast.makeText(context, "Camera button clicked", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        File photoFile = null;
        try {
            photoFile = createImageFile();
        } catch (IOException ex) {
            ex.printStackTrace();
            Toast.makeText(context, "Error creating image file", Toast.LENGTH_SHORT).show();
            return;
        }
        if (photoFile != null) {
            imageUri = FileProvider.getUriForFile(requireContext(),
                    "com.lochana.parkingassistant.fileprovider", photoFile);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, imageUri);
            try {
                cameraLauncher.launch(intent);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(context, "No camera app available. Please check your device settings.", Toast.LENGTH_LONG).show();
                Log.e("CameraError", "No activity found: " + e.getMessage());
            }
        }
    }

    private ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    imageAdapter.setImage(imageUri);
                    ImageButton clearImgBtn = getView().findViewById(R.id.img_clear_btn);
                    clearImgBtn.setVisibility(View.VISIBLE);
                }
            }
    );

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            if (requestCode == PICK_IMAGE_REQUEST && data != null) {
                Uri selectedImageUri = data.getData();
                // Show in ImageView or upload to Firebase
                imageView.setImageURI(selectedImageUri);
            } else if (requestCode == CAPTURE_IMAGE_REQUEST) {
                // imageUri is already set when capturing
                imageView.setImageURI(imageUri);
            }
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = requireActivity().getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    private void saveImageToCloudinary(Uri imageUri, OnUploadComplete callback) throws IOException {
        if (imageUri == null) {
            //Toast.makeText(requireContext(),"no image uri", Toast.LENGTH_SHORT).show();
            callback.onSuccess("");  // No image, return empty URL immediately
            return;
        }

        // Load bitmap from URI
        Bitmap bitmap = null;
        try {
            bitmap = MediaStore.Images.Media.getBitmap(context.getContentResolver(), imageUri);
        } catch (IOException e) {
            e.printStackTrace();
            callback.onError("Failed to load image");
            return;
        }

        // Correct orientation
        bitmap = rotateBitmapIfNeeded(bitmap, imageUri);

        // Compress and save to temp file
        File compressedFile = new File(context.getCacheDir(), "compressed_" + System.currentTimeMillis() + ".jpg");
        try (FileOutputStream out = new FileOutputStream(compressedFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out);  // 80% quality compression
        } catch (IOException e) {
            e.printStackTrace();
            callback.onError("Failed to compress image");
            return;
        }

//        MediaManager.get().upload(imageUri)
        MediaManager.get().upload(compressedFile.getPath())
                .unsigned("parking_place")
                .option("quality", "80")
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) {
                        // Optional: Show progress if needed
                        Toast.makeText(context, "Uploading image...", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {
                        // Optional: Update progress (e.g., progress bar)
                    }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        String secureUrl = (String) resultData.get("secure_url");
                        if (secureUrl != null) {
                            callback.onSuccess(secureUrl);
                            Toast.makeText(context, "Image uploaded to Cloudinary", Toast.LENGTH_SHORT).show();
                        } else {
                            callback.onError("Upload succeeded but no URL returned");
                        }
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        callback.onError(error.getDescription());
                        Toast.makeText(context, "Upload failed: " + error.getDescription(), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {
                        // Optional: Handle retry
                    }
                })
                .dispatch(context);  // Dispatch the upload
    }

    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);

        dialog.setOnShowListener(dialogInterface -> {
            BottomSheetDialog bottomSheetDialog = (BottomSheetDialog) dialogInterface;
            FrameLayout bottomSheet = bottomSheetDialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.setBackground(null); // Remove default background
            }
        });

        return dialog;
    }

    private Bitmap rotateBitmapIfNeeded(Bitmap bitmap, Uri imageUri) {
        ExifInterface exif = null;
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(imageUri);
            if (inputStream != null) {
                exif = new ExifInterface(inputStream);
                inputStream.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        if (exif == null) {
            return bitmap;
        }

        int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        Matrix matrix = new Matrix();

        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.postRotate(90);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.postRotate(180);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.postRotate(270);
                break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                matrix.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                matrix.postRotate(180);
                matrix.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_TRANSPOSE:
                matrix.postRotate(90);
                matrix.postScale(-1, 1);
                break;
            case ExifInterface.ORIENTATION_TRANSVERSE:
                matrix.postRotate(270);
                matrix.postScale(-1, 1);
                break;
            default:
                return bitmap;
        }

        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        try {
            // Only remove marker if it's a new parking location (i.e., not editing existing one)
            if (existingPoint == null && newParkingMarker != null && mapView != null) {
                newParkingMarker.remove(mapView);
                mapView.invalidate();
                parkingLocationHelper.setAddingParking(false); // Reset flag
            }
        } catch (Exception e) {
            Log.d("onDismissError", "Error removing marker on dismiss: " + e.getMessage());
        }
    }
}