<p align="center">
  <img src="docs/banner.svg" alt="Car Control: drive an ESP32 car from your phone" width="100%">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-7.0%2B-B56E4B?logo=android&logoColor=white&labelColor=140B0A" alt="Android 7.0 or newer">
  <img src="https://img.shields.io/badge/Java-XML%20views-BD4307?labelColor=140B0A" alt="Java with XML views">
  <img src="https://img.shields.io/badge/ESP32-Wi--Fi%20UDP-8A7978?logo=espressif&logoColor=white&labelColor=140B0A" alt="ESP32 over Wi-Fi UDP">
  <a href="#-the-finished-version-smars-control"><img src="https://img.shields.io/badge/finished%20version-SMARS%20Control-1F4FE0?labelColor=140B0A" alt="Finished version: SMARS Control"></a>
</p>

## 🏎️ What is Car Control?

Car Control turns an Android phone into a **Wi-Fi remote control** for a small ESP32 car. You steer with a joystick and see the car's distance sensor, motor speeds and battery live on the same screen.

No car nearby? A built-in **demo mode** simulates one.

This is the first version of my robot remote. The project then grew into [SMARS Control](#-the-finished-version-smars-control), which drives a real robot.

## 📸 Screenshots

<p align="center">
  <img src="docs/screenshots/drive.png" width="660" alt="Driving screen: joystick, modes, distance, motor speeds and STOP button">
  <img src="docs/screenshots/home.png" width="140" alt="Home screen: IP address, port and demo mode">
</p>

<p align="center"><i>Driving the simulated car in demo mode, and the home screen. The app is in French.</i></p>

## ✨ Features

| | Feature | Details |
|:---:|---|---|
| 🕹️ | **Joystick** | Speed and direction with one thumb, plus buttons to turn on the spot |
| 🤖 | **Three modes** | Manual, line following and obstacle avoidance |
| 📏 | **Distance gauge** | Green, then orange under 40 cm, then red under 20 cm |
| ⚙️ | **Motor speeds** | Left and right motors, with an adjustable speed limit |
| 💡 | **Lights and horn** | Headlights, hazard lights and horn |
| 📶 | **Connection status** | Link state, latency and battery voltage |
| 🛑 | **STOP button** | Stops the car and returns it to manual mode |
| 🎮 | **Demo mode** | Try the whole app without a car |

## 🏗️ Architecture

```mermaid
flowchart TB
    subgraph UI["📱 Screens"]
        HOME["MainActivity<br/>IP address, port, demo"]
        DRIVE["ControlActivity<br/>driving screen"]
        JOY["JoystickView<br/>custom joystick"]
    end

    subgraph LOGIC["🧠 Control"]
        VM["ControlViewModel<br/>sends motor speeds every 100 ms"]
        MIX["DriveMixer<br/>joystick to motor speeds"]
    end

    subgraph NET["📶 Connection"]
        LINK{"CarLink"}
        UDP["UdpCarLink<br/>real car"]
        DEMO["DemoCarLink<br/>simulated car"]
    end

    CAR["🚗 ESP32 car<br/>motors, sensors, lights"]

    HOME --> DRIVE
    JOY --> DRIVE
    DRIVE -->|"commands"| VM
    VM -->|"live state"| DRIVE
    VM --> MIX
    VM <--> LINK
    LINK --> UDP
    LINK --> DEMO
    UDP <-->|"Wi-Fi UDP, port 4210"| CAR

    classDef ui fill:#B56E4B,stroke:#E0A07A,color:#140B0A
    classDef logic fill:#BD4307,stroke:#E0A07A,color:#FFFFFF
    classDef net fill:#553A2F,stroke:#C98A66,color:#F6EEEC
    classDef car fill:#6DB88F,stroke:#3F8A62,color:#140B0A

    class HOME,DRIVE,JOY ui
    class VM,MIX logic
    class LINK,UDP,DEMO net
    class CAR car

    style UI fill:#140B0A,stroke:#B56E4B,color:#F6EEEC
    style LOGIC fill:#140B0A,stroke:#BD4307,color:#F6EEEC
    style NET fill:#140B0A,stroke:#8A7978,color:#F6EEEC
    linkStyle default stroke:#A69594,stroke-width:2px
```

🟤 screens · 🟠 control · ⚫ connection · 🟢 car

<details>
<summary><b>Code layout</b></summary>

| File | Role |
|---|---|
| `MainActivity` | Home screen and connection settings |
| `ControlActivity` | Driving screen |
| `ControlViewModel` | Keeps the connection, sends commands, reads telemetry |
| `JoystickView` | Joystick drawn from scratch |
| `DriveMixer` | Turns the joystick position into two motor speeds |
| `CarState`, `DriveMode` | State shown on screen and driving modes |
| `net/UdpCarLink` | Wi-Fi link with the real car |
| `net/DemoCarLink` | Simulated car |
| `net/Protocol` | Writes and reads the messages |

</details>

## 📡 How the phone talks to the car

The car creates its own Wi-Fi network and listens on `192.168.4.1`, port `4210`. Both values can be changed in the app. Messages are short lines of text:

| Direction | Message | Meaning |
|:---:|---|---|
| 📱 → 🚗 | `MOT 60 40` | Left and right motor speeds, from -100 to 100 |
| 📱 → 🚗 | `MODE LIGNE` | Change mode: `MANU`, `LIGNE` or `OBST` |
| 📱 → 🚗 | `STOP` | Stop the motors now |
| 🚗 → 📱 | `TEL dist=35 bat=7.4 g=60 d=40` | Distance, battery and motor speeds |

The full list, with lights, horn and latency, is in [PROTOCOLE.md](PROTOCOLE.md) (in French).

### Safety

- The car is told to stop as soon as you leave the driving screen.
- After a STOP, the car stays still until you release the joystick.
- `STOP` is sent twice, because a UDP message can get lost.
- The ESP32 program should also cut the motors after 500 ms without a message.

## 🚀 Getting started

**You need:** a recent version of Android Studio, and a phone with Android 7.0 or newer or an emulator.

```bash
git clone https://github.com/benabboufatimazohra/CarControl.git
```

1. Open the `CarControl` folder in Android Studio and wait for the Gradle sync to finish.
2. Press **Run ▶**.
3. **Without a car:** turn on **Mode démo**, then tap **Connecter**.
4. **With a car:** join the car's Wi-Fi network, check the IP address and port, then tap **Connecter**.

The ESP32 program is not in this repository. To build a compatible car, follow [PROTOCOLE.md](PROTOCOLE.md).

Unit tests cover the motor calculation and the messages:

```bash
./gradlew test
```

## 🏁 The finished version: SMARS Control

Car Control was the starting point. **[SMARS Control](https://github.com/benabboufatimazohra/smars-control)** is the finished version, and it works on a real robot: a small SMARS on tracks, driven by an ESP32-CAM.

<p align="center">
  <a href="https://github.com/benabboufatimazohra/smars-control"><img src="docs/smars/robot-front.jpg" height="300" alt="The SMARS robot from the front, with its camera and distance sensor"></a>
  <a href="https://github.com/benabboufatimazohra/smars-control"><img src="docs/smars/robot-back.jpg" height="300" alt="The SMARS robot from the back, switched on, with its voltage display"></a>
</p>

<p align="center">
  <a href="https://github.com/benabboufatimazohra/smars-control"><img src="docs/smars/app.png" width="620" alt="SMARS Control following a red ball in simulation"></a>
</p>

| | Car Control | SMARS Control |
|---|---|---|
| **Robot** | ESP32 car | SMARS on tracks with an ESP32-CAM |
| **Live video** | – | ✅ |
| **Follows a red object** | – | ✅ |
| **Finds the robot by itself** | – | ✅ |
| **Try without a robot** | ✅ Demo mode | ✅ Simulation |
| **Connection** | UDP | HTTP |
| **Languages** | French | French and English |

<p align="center">
  <a href="https://github.com/benabboufatimazohra/smars-control"><b>➡️ Discover SMARS Control</b></a>
</p>
