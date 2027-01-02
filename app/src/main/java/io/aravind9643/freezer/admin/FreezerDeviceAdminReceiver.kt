package io.aravind9643.freezer.admin

import android.app.admin.DeviceAdminReceiver

/** Lets Freezer be the device owner. Its name is part of the setup command, so it can't change. */
class FreezerDeviceAdminReceiver : DeviceAdminReceiver()
