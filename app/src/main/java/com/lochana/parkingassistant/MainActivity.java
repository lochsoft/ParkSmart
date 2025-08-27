package com.lochana.parkingassistant;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.cloudinary.android.MediaManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.lochana.parkingassistant.databinding.ActivityMainBinding;
import com.lochana.parkingassistant.ui.dashboard.DashboardFragment;
import com.lochana.parkingassistant.ui.contributions.ContributionsFragment;
import com.lochana.parkingassistant.ui.home.HomeFragment;
import com.lochana.parkingassistant.ui.notifications.NotificationsFragment;

import android.Manifest;
import android.widget.Toast;

import java.util.HashMap;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private Fragment homeFragment;
    private Fragment notificationsFragment;
    private Fragment dashboardFragment;
    private Fragment activeFragment;
    private Fragment contributionsFragment;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;
    private static final int NOTIFICATION_PERMISSION_REQUEST_CODE = 101;
    private LocationHelper locationHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        locationHelper = new LocationHelper(this);

        // For Cloudinary - consider moving config to buildConfig or strings.xml for production
        HashMap<String, String> config = new HashMap<>();
        config.put("cloud_name", "dzb0zfgnf");  // Replace with your cloud name
        config.put("secure", "true");  // For HTTPS URLs
        // Optional: config.put("api_key", "your_api_key"); config.put("api_secret", "your_api_secret"); for signed uploads
        try {
            MediaManager.init(this, config);
        } catch (Exception e) {
            Toast.makeText(this, "Failed to initialize Cloudinary: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }

        // Request notification permissions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION_REQUEST_CODE);
            } else {
                checkAndShowWelcomeNotification();
            }
        } else {
            checkAndShowWelcomeNotification();
        }

        // Request location access
        locationHelper.requestLocationPermission(this, LOCATION_PERMISSION_REQUEST_CODE);

        // Notification channel setup
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "channel_id",  // ID
                    "Default Channel",     // Name
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Default Channel for Firebase Notifications");

            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        // Internet check - perform before setting up UI if possible
        checkInternetAndShowRetry();

    }

    private void setupUI() {
        BottomNavigationView bottomNavigationView = binding.navView;
        // Initialize fragments
        homeFragment = new HomeFragment();
        notificationsFragment = new NotificationsFragment();
        dashboardFragment = new DashboardFragment();
        contributionsFragment = new ContributionsFragment();
        activeFragment = homeFragment;

        // Add fragments once and show the initial one
        getSupportFragmentManager().beginTransaction()
                .add(R.id.nav_host_fragment_activity_main, contributionsFragment, "4").hide(contributionsFragment).commit();
        getSupportFragmentManager().beginTransaction()
                .add(R.id.nav_host_fragment_activity_main, dashboardFragment, "3").hide(dashboardFragment).commit();
        getSupportFragmentManager().beginTransaction()
                .add(R.id.nav_host_fragment_activity_main, notificationsFragment, "2").hide(notificationsFragment).commit();
        getSupportFragmentManager().beginTransaction()
                .add(R.id.nav_host_fragment_activity_main, homeFragment, "1").commit();

        bottomNavigationView.setOnNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.navigation_home) {
                switchFragment(homeFragment);
            } else if (id == R.id.navigation_notifications) {
                switchFragment(notificationsFragment);
            } else if (id == R.id.navigation_dashboard) {
                switchFragment(dashboardFragment);
            } else if (id == R.id.navigation_contributions) {
                switchFragment(contributionsFragment);
            }
            return true;
        });
    }

    private void checkAndShowWelcomeNotification() {
        SharedPreferences prefs = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        boolean firstLaunch = prefs.getBoolean("isFirstLaunch", true);

        if (firstLaunch) {
            showWelcomeNotification();

            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean("isFirstLaunch", false);
            editor.apply();
        }
    }

    private void showWelcomeNotification() {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "channel_id")
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle("Welcome!")
                .setContentText("Thanks for installing ParkSmart.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        NotificationManagerCompat manager = NotificationManagerCompat.from(this);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            manager.notify(1001, builder.build());
        }
    }

    // Permission result handling
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == NOTIFICATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted
                checkAndShowWelcomeNotification();
            } else {
                // Show explanation
                Toast.makeText(this, "Please enable Notification permissions from app settings.", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted, proceed with location features
                locationHelper.onLocationPermissionGranted();
            } else {
                // Permission denied, handle gracefully
                Toast.makeText(this, "Please enable Location permissions from app settings.", Toast.LENGTH_SHORT).show();
                // Optionally disable location-dependent features
            }
        }
    }

    // Switch according to bottom navigation bar
    private void switchFragment(Fragment targetFragment) {
        if (targetFragment != activeFragment) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .hide(activeFragment)
                    .show(targetFragment)
                    .commit();
            activeFragment = targetFragment;
        }
    }

    public void checkInternetAndShowRetry() {
        if (!isInternetAvailable()) {
            showRetryDialog();
        } else {
            setupUI();  // Setup UI only if internet is available
        }
    }

    private boolean isInternetAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Network network = cm.getActiveNetwork();
                if (network == null) return false;
                NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);
                return capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
            } else {
                // Fallback for older APIs (deprecated but for compatibility)
                android.net.NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
                return activeNetwork != null && activeNetwork.isConnected();
            }
        }
        return false;
    }

    private void showRetryDialog() {
        new AlertDialog.Builder(this)
                .setTitle("No Internet Connection")
                .setMessage("Please check your internet connection and try again.")
                .setCancelable(false)
                .setPositiveButton("Retry", (dialog, which) -> checkInternetAndShowRetry())
                .setNegativeButton("Exit", (dialog, which) -> finish())
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Release resources if needed
        if (locationHelper != null) {
            locationHelper.releaseResources();
        }
    }
}

//package com.lochana.parkingassistant;
//
//import android.app.NotificationChannel;
//import android.app.NotificationManager;
//import android.content.Context;
//import android.content.Intent;
//import android.content.SharedPreferences;
//import android.content.pm.PackageManager;
//import android.net.ConnectivityManager;
//import android.net.NetworkInfo;
//import android.os.Build;
//import android.os.Bundle;
//
//import androidx.appcompat.app.AlertDialog;
//import androidx.appcompat.app.AppCompatActivity;
//import androidx.core.app.ActivityCompat;
//import androidx.core.app.NotificationCompat;
//import androidx.core.app.NotificationManagerCompat;
//import androidx.core.content.ContextCompat;
//import androidx.core.view.ViewCompat;
//import androidx.core.view.WindowCompat;
//import androidx.fragment.app.Fragment;
//import androidx.fragment.app.FragmentManager;
//
//import com.cloudinary.android.MediaManager;
//import com.google.android.gms.location.GeofencingClient;
//import com.google.android.gms.location.LocationServices;
//import com.google.android.material.bottomnavigation.BottomNavigationView;
//import com.google.firebase.auth.FirebaseAuth;
//import com.google.firebase.auth.FirebaseUser;
//import com.lochana.parkingassistant.databinding.ActivityMainBinding;
//import com.lochana.parkingassistant.ui.dashboard.DashboardFragment;
//import com.lochana.parkingassistant.ui.contributions.ContributionsFragment;
//import com.lochana.parkingassistant.ui.home.HomeFragment;
//import com.lochana.parkingassistant.ui.notifications.NotificationsFragment;
//
//import android.Manifest;
//import android.view.ViewGroup;
//import android.widget.FrameLayout;
//import android.widget.Toast;
//
//import java.util.HashMap;
//
//public class MainActivity extends AppCompatActivity {
//
//    private ActivityMainBinding binding;
//    private Fragment homeFragment;
//    private Fragment notificationsFragment;
//    private Fragment dashboardFragment;
//    private Fragment activeFragment;
//    private Fragment contributionFragment;
//    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;
//    private LocationHelper locationHelper;
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        binding = ActivityMainBinding.inflate(getLayoutInflater());
//        setContentView(binding.getRoot());
//        locationHelper = new LocationHelper(this);
//
//        /// for cloudinary
//        HashMap<String, String> config = new HashMap<>();
//        config.put("cloud_name", "dzb0zfgnf");  // Replace with your cloud name
//        config.put("secure", "true");  // For HTTPS URLs
//        // Optional: config.put("api_key", "your_api_key"); config.put("api_secret", "your_api_secret"); for signed uploads
//        MediaManager.init(this, config);
//
//        // request notification_item.xml permissions
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
//            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
//                    != PackageManager.PERMISSION_GRANTED) {
//                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
//            } else {
//                checkAndShowWelcomeNotification();
//            }
//        } else {
//            checkAndShowWelcomeNotification();
//        }
//
//        /// request location access
//        locationHelper.requestLocationPermission(this, LOCATION_PERMISSION_REQUEST_CODE);
//
//        BottomNavigationView bottomNavigationView = binding.navView;
//        // Initialize fragments
//        homeFragment = new HomeFragment();
//        notificationsFragment = new NotificationsFragment();
//        dashboardFragment = new DashboardFragment();
//        contributionFragment = new ContributionsFragment();
//        activeFragment = homeFragment;
//
//        // Add fragments once and show the initial one
//        FragmentManager fragmentManager = getSupportFragmentManager();
//        fragmentManager.beginTransaction().add(R.id.nav_host_fragment_activity_main, contributionFragment, "4").hide(contributionFragment).commit();
//        fragmentManager.beginTransaction().add(R.id.nav_host_fragment_activity_main, dashboardFragment, "3").hide(dashboardFragment).commit();
//        fragmentManager.beginTransaction().add(R.id.nav_host_fragment_activity_main, notificationsFragment, "2").hide(notificationsFragment).commit();
//        fragmentManager.beginTransaction().add(R.id.nav_host_fragment_activity_main, homeFragment, "1").commit();
//
//        bottomNavigationView.setOnNavigationItemSelectedListener(item -> {
//            int id = item.getItemId();
//            if (id == R.id.navigation_home) {
//                switchFragment(homeFragment);
//            }
//            else if (id == R.id.navigation_notifications) {
//                switchFragment(notificationsFragment);
//            }
//            else if (id == R.id.navigation_dashboard) {
//                switchFragment(dashboardFragment);
//            }
//            else if (id == R.id.navigation_contributions) {
//                switchFragment(contributionFragment);
//            }
//            return true;
//        });
//
//        // Internet check
//        checkInternetAndShowRetry();
//
//        // notification_item.xml handler
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            NotificationChannel channel = new NotificationChannel(
//                    "channel_id",  // ID
//                    "Default Channel",     // Name
//                    NotificationManager.IMPORTANCE_DEFAULT
//            );
//            channel.setDescription("Default Channel for Firebase Notifications");
//
//            NotificationManager manager = getSystemService(NotificationManager.class);
//            if (manager != null) {
//                manager.createNotificationChannel(channel);
//            }
//        }
//    }
//
//    private void checkAndShowWelcomeNotification() {
//        SharedPreferences prefs = getSharedPreferences("MyPrefs", MODE_PRIVATE);
//        boolean firstLaunch = prefs.getBoolean("firstLaunch1", true);
//
//        if (firstLaunch) {
//            showWelcomeNotification();
//
//            SharedPreferences.Editor editor = prefs.edit();
//            editor.putBoolean("firstLaunch1", false);
//            editor.apply();
//        }
//    }
//
//    private void showWelcomeNotification() {
//        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "channel_id")
//                .setSmallIcon(R.drawable.ic_notifications)
//                .setContentTitle("Welcome!")
//                .setContentText("Thanks for installing Parking Assistant.")
//                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
//                .setAutoCancel(true);
//
//        NotificationManagerCompat manager = NotificationManagerCompat.from(this);
//
//        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
//            manager.notify(1001, builder.build());
//        }
//    }
//
//    // notification_item.xml handling
//    @Override
//    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
//        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
//        if (requestCode == 101) {
//            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
//                // Permission granted
//                checkAndShowWelcomeNotification();
//            } else {
//                // Show explanation or disable notifications
//                Toast.makeText(this, "Please unable Location permission from app settings!!", Toast.LENGTH_SHORT).show();
//            }
//        }
//    }
//
//    // switch according to bottom navigation bar
//    private void switchFragment(Fragment targetFragment) {
//        if (targetFragment != activeFragment) {
//            getSupportFragmentManager()
//                    .beginTransaction()
//                    .hide(activeFragment)
//                    .show(targetFragment)
//                    .commit();
//            activeFragment = targetFragment;
//        }
//    }
//
//    public void checkInternetAndShowRetry() {
//        if (!isInternetAvailable()) {
//            showRetryDialog();
//        }
//    }
//
//    private boolean isInternetAvailable() {
//        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
//        if (cm != null) {
//            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
//            return activeNetwork != null && activeNetwork.isConnected();
//        }
//        return false;
//    }
//
//    private void showRetryDialog() {
//        new AlertDialog.Builder(this)
//                .setTitle("No Internet Connection")
//                .setMessage("Please check your internet connection and try again.")
//                .setCancelable(false)
//                .setPositiveButton("Retry", (dialog, which) -> checkInternetAndShowRetry())
//                .setNegativeButton("Exit", (dialog, which) -> finish())
//                .show();
//    }
//}
