import json, os
P = json.load(open('/home/claude/tr6/parts.json'))
HEAD, SCROLL_OPEN, SCROLL_CLOSE, AD = P['HEAD'], P['SCROLL_OPEN'], P['SCROLL_CLOSE'], P['AD']
R = '/home/claude/clockwithseconds'
def w(p, s):
    os.makedirs(os.path.dirname(p), exist_ok=True); open(p, 'w', encoding='utf-8').write(s)
def manifest(perms, activity_extra='', app_extra=''):
    return f'''<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="com.google.android.gms.permission.AD_ID" />
{perms}
    <application
        android:allowBackup="false"
        android:icon="@drawable/iconapp"
        android:roundIcon="@drawable/iconapp"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/AppTheme">

        <meta-data
            android:name="com.google.android.gms.ads.APPLICATION_ID"
            android:value="@string/admob_app_id" />

        <activity
            android:name=".MainActivity"
            android:configChanges="orientation|screenSize|screenLayout|keyboardHidden|smallestScreenSize"
            android:exported="true"
            android:windowSoftInputMode="stateHidden|adjustResize"
            android:launchMode="singleTop"{activity_extra}>
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
{app_extra}    </application>
</manifest>
'''
