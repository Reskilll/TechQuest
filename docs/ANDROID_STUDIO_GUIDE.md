# Running NeuralForge in Android Studio

This guide details the step-by-step process to import, configure, and run the **NeuralForge** project using **Android Studio** properly.

---

## 1. Prerequisites
Before importing the project, make sure you have the following installed:
* **Android Studio**: *Ladybug (2024.2.1)* or newer is highly recommended.
* **JDK**: JDK 17 or JDK 21 (bundled with modern versions of Android Studio).
* **Android SDK**: API level 35 (Android 15) SDK platform and build tools.

---

## 2. Setting Up Android Studio & Importing

### Step 1: Open/Import Project
1. Launch **Android Studio**.
2. On the welcome screen, click **Open** (or go to `File` > `Open...` if a project is already open).
3. Navigate to your cloned `/NeuralForge2` directory.
4. Select the root folder and click **OK**.
5. Wait for the initial indexing and build to start.

### Step 2: Configure JDK (Gradle JVM)
Ensure that Android Studio is using the correct JDK version to run Gradle tasks:
1. Go to **Settings** (on Windows/Linux: `File` > `Settings`; on macOS: `Android Studio` > `Settings...` or `Preferences...`).
2. Navigate to **Build, Execution, Deployment** > **Build Tools** > **Gradle**.
3. Under **Gradle JDK**, select **Gradle JDK** (we recommend choosing the **jbr-17** or **jbr-21** bundled JDK, or any external JDK 17+).
4. Click **Apply** and then **OK**.

---

## 3. Configuring Project Properties & Environment

The app compiles configuration keys from `local.properties`. Follow these steps to ensure compilation succeeds:

1. Locate the `local.properties` file in the root directory. If it is missing, create one.
2. Ensure it contains the path to your Android SDK (replace `<your-username>` with your local profile name or locate your SDK installation path):
   ```properties
   # macOS SDK Path Example:
   sdk.dir=/Users/<your-username>/Library/Android/sdk

   # Windows SDK Path Example:
   # sdk.dir=C\:\\Users\\<your-username>\\AppData\\Local\\Android\\Sdk
   ```
3. Add your OpenRouter credentials (as defined in `.env.sample`):
   ```properties
   OPENROUTER_API_KEY=sk-or-v1-your-actual-api-key-here
   OPENROUTER_MODEL=minimax/minimax-01
   ```
4. Perform a **Gradle Sync**:
   * Click the **Sync Project with Gradle Files** icon (the small elephant logo with a circular arrow) in the top-right toolbar.
   * Alternatively, go to `File` > `Sync Project with Gradle Files`.
   * Wait for the sync to complete. The status bar at the bottom should say **Gradle sync finished**.

---

## 4. Setting Up Devices

To run the app, you need either a running Virtual Device (Emulator) or a Connected Physical Device.

### Option A: Using the Emulator (Virtual Device)
1. Open the **Device Manager** from the right tool window bar (or go to `Tools` > `Device Manager`).
2. Click **Create virtual device**.
3. Choose a device definition (e.g., **Pixel 8**) and click **Next**.
4. Select a system image (we recommend **API 34** or **API 35** image, Google Play version).
5. Click **Next**, name your device, and click **Finish**.
6. Launch the emulator by clicking the green **Play** button next to it.

### Option B: Using a Physical Android Device
1. On your Android phone, enable **Developer Options**:
   * Go to `Settings` > `About Phone` and tap **Build Number** 7 times until you see the developer prompt.
2. Enable **USB Debugging**:
   * Go to `Settings` > `System` > `Developer options` and turn on **USB debugging**.
3. Connect your phone to your computer via USB.
4. Allow debugging permissions when prompted on your phone screen.

---

## 5. Running the App

1. Look at the run configuration selector in the top-middle toolbar of Android Studio. Ensure **app** is selected.
2. Select your target device (your connected phone or the active emulator) from the drop-down menu next to the app selector.
3. Click the green **Run ▶** button (or press `Shift + F10` / `Control + R`).
4. Android Studio will build the APK, install it on the device, and open the NeuralForge app automatically.

---

## 6. Troubleshooting Android Studio Specific Errors

### 🔴 Gradle Sync Failure: "Unsupported Class Version"
* **Reason:** Your Gradle JVM in Android Studio is configured to an old version (like JDK 8 or 11).
* **Fix:** Go to `Settings` > `Build, Execution, Deployment` > `Build Tools` > `Gradle` and verify that the **Gradle JDK** is set to **JDK 17** or **JDK 21**. Then click Sync again.

### 🔴 "SDK location not found" or "sdk.dir" missing
* **Reason:** The `local.properties` file is missing or has an incorrect path for `sdk.dir`.
* **Fix:** Make sure `local.properties` exists in the exact root folder of the project, and check that the path uses double backslashes `\\` on Windows, or standard forward slashes `/` on macOS/Linux.

### 🔴 BuildConfig field issues / Code cannot resolve `BuildConfig`
* **Reason:** Gradle build has not run yet to generate the `BuildConfig` class containing the keys.
* **Fix:** Build the project once by going to **Build** > **Make Project** (or `Cmd+F9` / `Ctrl+F9`).

### 🔴 App builds but fails to run with API call errors
* **Reason:** Invalid or inactive OpenRouter key in `local.properties`.
* **Fix:** Check that `OPENROUTER_API_KEY` is set correctly and check your credits/usage at [openrouter.ai](https://openrouter.ai).
