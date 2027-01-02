package io.aravind9643.freezer.admin

import android.app.admin.DeviceAdminReceiver

/** Lets Freezer be the device owner. Its name is part of the setup command and Android stores it as the owner, so it stays in admin/ under this name. */
class FreezerDeviceAdminReceiver : DeviceAdminReceiver()
