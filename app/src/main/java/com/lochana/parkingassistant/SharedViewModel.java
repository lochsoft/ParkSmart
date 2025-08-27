package com.lochana.parkingassistant;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class SharedViewModel extends ViewModel {
    // LiveData to hold the ID of the location selected by the notification
    private final MutableLiveData<String> _selectedLocationId = new MutableLiveData<>();
    public LiveData<String> selectedLocationId = _selectedLocationId;

    /**
     * Sets the ID of the location to be highlighted/shown.
     * This will trigger observers in HomeFragment.
     * @param locationId The ID of the location.
     */
    public void selectLocation(String locationId) {
        _selectedLocationId.setValue(locationId);
    }

    /**
     * Clears the selected location ID after it has been handled.
     * This prevents re-handling the same location on configuration changes.
     */
    public void clearSelectedLocation() {
        _selectedLocationId.setValue(null);
    }
}