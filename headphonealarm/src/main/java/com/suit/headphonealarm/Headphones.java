package com.suit.headphonealarm;

import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;

/** Tells whether wired, USB or Bluetooth headphones are the phone's current sound output. */
final class Headphones {

    private Headphones() { }

    static boolean connected(Context context) {
        AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return false;
        for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            switch (d.getType()) {
                case AudioDeviceInfo.TYPE_WIRED_HEADSET:
                case AudioDeviceInfo.TYPE_WIRED_HEADPHONES:
                case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP:
                case AudioDeviceInfo.TYPE_USB_HEADSET:      // API 26
                case 23:                                    // TYPE_HEARING_AID (API 28)
                case 26:                                    // TYPE_BLE_HEADSET (API 31)
                    return true;
                default:
            }
        }
        return false;
    }
}
