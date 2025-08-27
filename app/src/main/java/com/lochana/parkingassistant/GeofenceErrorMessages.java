package com.lochana.parkingassistant;

import android.content.Context;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.location.GeofenceStatusCodes;

/**
 * Geofence error codes mapped to error messages.
 */
public final class GeofenceErrorMessages {
    private GeofenceErrorMessages() {} // Prevents instantiation

    /**
     * Returns the error string for a geofencing error code.
     */
    public static String getErrorString(Context context, int errorCode) {
        switch (errorCode) {
            case GeofenceStatusCodes.GEOFENCE_NOT_AVAILABLE:
                return "Geofence service is not available now. Go to Settings > Location > Google Location Reporting and check whether the service is enabled.";
            case GeofenceStatusCodes.GEOFENCE_TOO_MANY_GEOFENCES:
                return "Your app has registered too many geofences. The max is 100 per app.";
            case GeofenceStatusCodes.GEOFENCE_TOO_MANY_PENDING_INTENTS:
                return "You have provided too many PendingIntents to the addGeofences API. The max is 5.";
            case GeofenceStatusCodes.API_NOT_CONNECTED:
                return "Google Play Services is not connected. Check your device's Google Play Services status.";
            case GeofenceStatusCodes.ERROR: // General error
                return "An unknown error occurred with Geofence service.";
            default:
                return "Unknown error: the Geofence service is not available.";
        }
    }

    public static String getErrorString(Context context, Exception e) {
        if (e instanceof ApiException) {
            return getErrorString(context, ((ApiException) e).getStatusCode());
        }
        return e.getLocalizedMessage();
    }
}