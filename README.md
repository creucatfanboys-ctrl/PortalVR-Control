# PortalVR — PC Joy-Con bridge + Android VR receiver

This is an initial source project for the requested architecture:

- **PC:** pairs with both Joy-Cons over Bluetooth; reads buttons, sticks, accelerometer and gyro; broadcasts state over WebSocket.
- **Android:** connects to the PC over Wi-Fi or USB ADB reverse; shows a split-screen stereo VR preview; reads phone orientation; can run MediaPipe hand tracking through the phone camera.
- **USB and Wi-Fi:** both paths use the same WebSocket port (8765).

## 1. PC setup (Windows)
1. Install Python 3.10 or newer.
2. Pair both Joy-Cons in Windows Bluetooth settings.
3. Open PowerShell in `pc-bridge`.
4. Run:
   ```powershell
   py -m pip install -r requirements.txt
   py portalvr_bridge.py
   ```
5. Allow Python through Windows Firewall on private networks. The script prints the PC's LAN IP.

## 2. Android setup
1. Build/install the APK from GitHub Actions (workflow: **Build PortalVR APK**).
2. Put the phone and PC on the same Wi-Fi.
3. In PortalVR, enter the PC IP and tap **Wi-Fi connect**.

### USB mode
1. Enable Android Developer options and USB debugging.
2. Connect the phone to the PC and approve the debugging prompt.
3. Run on the PC:
   ```powershell
   adb reverse tcp:8765 tcp:8765
   ```
4. Tap **USB connect** in PortalVR.

## 3. VR and hand tracking
- Insert the phone into a landscape phone VR headset and adjust lens alignment/IPD.
- The app renders a side-by-side stereo preview and uses Android device-orientation sensors for head rotation.
- Tap **Enable hand tracking** and grant camera permission. MediaPipe Hands is loaded from jsDelivr, so the first launch needs internet.
- Hand tracking requires the selected phone camera to have an unobstructed view of the hands. If the phone is fully enclosed in a headset with no camera opening, simultaneous camera hand tracking is physically unavailable; use a headset with a camera cutout or an external camera feed.

## Important status / limitations
- This is a first integration build, not a finished universal VR runtime. The included stereo scene is a tracking/connection test scene; it does not convert arbitrary Android apps or games into stereoscopic VR.
- Joy-Con Python driver compatibility depends on Windows Bluetooth/HID drivers and controller pairing. The driver API is based on `joycon-python`; verify both controllers are detected before testing the phone.
- This project has not been built or tested on your exact PC/phone in this session. GitHub Actions must succeed before treating the APK as installable.
- WebSocket traffic is plain `ws://` on your private LAN. Use only on a trusted local network; do not expose port 8765 to the internet.
