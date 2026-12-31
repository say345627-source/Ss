package com.safeguard.blocker.admin

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

class SafeGuardDeviceAdmin : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "إلغاء صلاحية المسؤول سيؤدي لتعطيل الحماية. يرجى الالتزام بوضع القفل."
    }
}
