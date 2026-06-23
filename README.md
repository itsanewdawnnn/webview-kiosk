# 📱 WebView Kiosk — Android Dedicated Device WebView

**WebView Kiosk** is a modern Android kiosk solution designed to transform smartphones, tablets, and dedicated devices into secure single-purpose terminals.

Built with **Kotlin**, **Jetpack Compose**, and Android's **Device Policy Manager (DPM)** framework, WebView Kiosk provides a controlled fullscreen environment for web applications, dashboards, digital signage, self-service terminals, and enterprise deployments.

The application combines **Device Owner management**, **Lock Task Mode**, **automatic boot recovery**, and **PIN-protected administration** into a lightweight package that requires no external infrastructure or backend services.

---

## 🏛 System Architecture

WebView Kiosk follows a layered architecture that separates device management, kiosk enforcement, and web content rendering.

### 1. Device Management Layer

Responsible for ownership, policy enforcement, and system restrictions.

**Core Responsibilities**

* Device Owner Management
* Lock Task Configuration
* Status Bar Restriction
* Keyguard Control
* Device Policy Enforcement
* Dedicated Device Provisioning

The application leverages Android's Device Policy APIs to create a secure dedicated-device experience.

---

### 2. Kiosk Runtime Layer

Handles kiosk enforcement while the application is running.

**Core Responsibilities**

* Lock Task Mode Management
* Persistent Immersive Fullscreen Mode
* Hardware Back Button Locking
* Automatic Kiosk Recovery
* Device State Monitoring
* Runtime Policy Synchronization

The runtime continuously validates ownership and kiosk status to ensure uninterrupted operation.

---

### 3. WebView Engine Layer

Provides the web environment presented to end users.

**Core Responsibilities**

* Fullscreen WebView Rendering
* JavaScript Execution
* DOM Storage Support
* Media Playback Support
* Camera Permission Handling
* Dynamic URL Loading

The engine is optimized for web-based kiosk deployments and modern web applications.

---

## 🎨 Design Philosophy

* Dedicated Device First
* Reliability Over Complexity
* Minimal User Surface
* Administrative Control
* Persistent Kiosk Enforcement
* Touch-Friendly Experience
* Modern Native Android Interface

---

## ✨ Interface Highlights

### Dedicated WebView Runtime

Displays any web application or website in a dedicated fullscreen environment.

Supported scenarios include:

* Digital Signage
* Internal Dashboards
* Point of Sale Systems
* Information Displays
* Self-Service Terminals
* Monitoring Panels
* Enterprise Portals

---

### PIN-Protected Administration

Administrative controls are protected by a configurable PIN.

Available administrative actions:

* Change WebView URL
* Change Administrative PIN
* Enable or Disable Kiosk Mode
* Configure Auto Launch
* Configure Stay Awake
* Remove Device Owner

---

### Modern Compose-Based Interface

Built entirely using Jetpack Compose.

Features include:

* Material Design 3 Components
* Native Android Performance
* Responsive Layouts
* Animated Transitions
* State-Driven UI Architecture

---

## 🔐 Security Model

WebView Kiosk implements multiple layers of kiosk enforcement.

### Device Owner Enforcement

When configured as Device Owner, the application gains access to dedicated-device management capabilities.

Capabilities include:

* Lock Task Mode
* Keyguard Management
* Status Bar Restriction
* Device Policy Enforcement

---

### Kiosk Protection

The application actively prevents common exit paths.

Protected areas include:

* Hardware Back Button
* Lock Task Escape
* System Navigation
* Status Bar Access
* Unintended User Actions

---

### Administrative Authentication

Sensitive operations require PIN verification.

Protected actions include:

* URL Configuration
* PIN Modification
* Kiosk Administration
* Device Configuration Changes

---

## 🔄 Boot Persistence

WebView Kiosk can automatically recover after device reboot.

Recovery flow:

1. Device boots
2. Boot receiver is triggered
3. Application launches automatically
4. WebView loads configured URL
5. Kiosk mode is restored

This behavior ensures uninterrupted operation for unattended deployments.

---

## 🧩 Functional Overview

| Layer             | Responsibility                  | Technology          |
| ----------------- | ------------------------------- | ------------------- |
| Device Management | Ownership & policy enforcement  | DevicePolicyManager |
| Kiosk Runtime     | Lock task management            | Android Framework   |
| Interface         | Administrative controls         | Jetpack Compose     |
| Web Engine        | Web content rendering           | Android WebView     |
| Storage           | Local configuration persistence | SharedPreferences   |
| Boot Recovery     | Automatic relaunch              | BroadcastReceiver   |

---

## ⚙️ Core Features

### Device Owner Support

* Dedicated Device Provisioning
* Device Policy Management
* Runtime Owner Detection
* Owner Status Monitoring

### Kiosk Mode

* Lock Task Mode
* Fullscreen Operation
* System UI Suppression
* Navigation Restriction

### WebView Features

* JavaScript Support
* DOM Storage Support
* Responsive Content Rendering
* Camera Access
* Media Playback Support

### Device Controls

* Auto Launch After Boot
* Stay Awake Mode
* Dynamic URL Configuration
* Runtime Status Monitoring

### Administration

* PIN Authentication
* URL Management
* Device Owner Removal
* Kiosk Status Monitoring
* Configuration Management

---

## 🚀 Deployment

### Requirements

* Android 8.0 or later
* ADB access
* Device Owner provisioning support

---

### Installation

1. Build or install the APK.
2. Launch the application.
3. Configure the desired URL.
4. Provision the device as Device Owner.
5. Enable kiosk mode.

---

### Device Owner Provisioning

Before provisioning:

* Remove all Google accounts from the device.
* Enable USB debugging.
* Connect the device through ADB.

Run:

```bash
adb shell dpm set-device-owner com.itsanewdawnnn.kiosk/.DeviceAdminReceiver
```

After successful provisioning:

* Device Owner becomes active
* Kiosk controls become available
* Lock Task Mode can be enforced
* Device restrictions become manageable

---

## 📋 Configuration

The application stores configuration locally using SharedPreferences.

| Setting      | Description                     |
| ------------ | ------------------------------- |
| URL          | WebView destination URL         |
| PIN          | Administrative access PIN       |
| Auto Launch  | Launch application after reboot |
| Stay Awake   | Prevent screen sleep            |
| Device Owner | Dedicated-device management     |

---

## 🔄 Runtime Recovery

WebView Kiosk continuously verifies kiosk integrity.

Recovery mechanisms include:

* Device Owner Monitoring
* Runtime Status Validation
* Focus-Based Reactivation
* Broadcast Synchronization
* Automatic Kiosk Re-Enable
* Periodic Ownership Verification

These safeguards help maintain uninterrupted kiosk operation.

---

## ⚡ Technical Characteristics

* Kotlin
* Jetpack Compose
* Material Design 3
* Android WebView
* Device Policy Manager
* Lock Task Mode
* SharedPreferences
* Broadcast Receivers
* Immersive Fullscreen Mode
* No External Backend
* No Cloud Dependencies

---

## 🎯 Use Cases

### Enterprise

* Internal Dashboards
* Workforce Portals
* Attendance Systems
* Production Monitoring

### Retail

* Point of Sale Systems
* Self-Service Kiosks
* Product Catalog Displays

### Public Information

* Information Boards
* Visitor Displays
* Digital Directories

### Industrial

* Machine Monitoring Panels
* Factory Dashboards
* Operational Displays

### Education

* Learning Portals
* Student Information Terminals

---

## 📄 License

This project is released as open-source software.

Built with precision.  
Designed with restraint.
