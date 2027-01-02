# Privacy Policy for Freezer

**Last updated: January 2, 2027**

This Privacy Policy describes how **Freezer** ("we", "our", or "us") collects, uses, and discloses your information.

## 1. Data Collection and Usage

**We do not collect, store, or share any personal user data.**

Freezer is designed to operate entirely locally on your device. It goes online only when you tap **Settings > Updates**: it then asks GitHub (`api.github.com`) for the latest Freezer release and, if you choose to install it, downloads the APK from GitHub. No information about you or your apps is sent. GitHub sees the request like any web request (see [GitHub's privacy statement](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement)). There are no analytics or background connections.

## 2. Permissions and Their Purpose

To function correctly, Freezer requires specific Android permissions. These are used solely for the app's core functionality:

*   **Query All Packages (`QUERY_ALL_PACKAGES`):** Required to list the applications installed on your device so you can select which ones to freeze.
*   **Shizuku / Root Access:** Used to execute the necessary shell commands to disable (freeze) and enable (defrost) applications.
*   **Device Admin (`BIND_DEVICE_ADMIN`):** (Optional) Used as an alternative method to freeze apps if you choose to set Freezer as the Device Owner.
*   **Notification Listener:** (Optional) Used to detect if an app has active notifications, preventing accidental freezing of apps that are currently doing important work.
*   **Usage Stats:** (Optional) Used to find the app you were just using, so auto-freeze can leave it alone.
*   **Internet and Install Packages (`INTERNET`, `REQUEST_INSTALL_PACKAGES`):** Used only when you check for an update, to fetch it from GitHub and hand it to Android's installer.
*   **Notifications, Foreground Service, Wake Lock and Start at Boot:** Used to run auto-freeze after the screen turns off, and to start it again after a restart.

## 3. Data Storage

All preferences (such as your list of frozen apps and settings) are stored locally on your device using Android's standard `SharedPreferences`. This data is removed if you uninstall the application. If Android's own backup is turned on, your phone may include these preferences in its backup.

## 4. Third-Party Services

Since the app relies on **Shizuku** for non-root privileges, interactions with the Shizuku API are handled locally between processes on your device. We do not integrate with any third-party SDKs for analytics, advertising, or tracking.

## 5. Changes to This Privacy Policy

We may update our Privacy Policy from time to time. However, since our core principle is "local-only operation," any changes will likely be minor clarifications. You are advised to review this page periodically for any changes.

## 6. Contact Us

If you have any questions or suggestions about our Privacy Policy, do not hesitate to contact us at:

**GitHub:** [Open an issue](https://github.com/aravind9643/freezer-android/issues)
