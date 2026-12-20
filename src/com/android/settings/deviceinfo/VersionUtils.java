
package com.android.settings.deviceinfo;

import android.os.SystemProperties;

public class VersionUtils {
    public static String getAtigaOSVersion(){
        return SystemProperties.get("id.my.atigaos.version.display","");
    }
}