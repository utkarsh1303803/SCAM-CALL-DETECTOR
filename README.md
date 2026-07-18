# 🛡️ AI Scam Call Detector

An intelligent Android application that uses AI and real-time audio analysis to detect and alert users about potential scam calls. The app leverages Google's Gemini AI, speech recognition, and audio feature extraction to identify suspicious calling patterns and protect users from fraud.

## ✨ Features

### 🎯 Core Capabilities
- **Real-time Call Monitoring** - Automatically detects incoming calls and starts monitoring
- **AI-Powered Scam Detection** - Uses Google Gemini AI to analyze conversation context and identify scam patterns
- **Audio Analysis** - MFCC (Mel-Frequency Cepstral Coefficients) extraction for voice pattern analysis
- **Speech-to-Text** - Real-time transcription of call conversations
- **Instant Alerts** - Overlay alerts and notifications when suspicious activity is detected
- **Background Service** - Runs continuously in the background without draining battery

### 🔔 Alert System
- **Overlay Alert Window** - Real-time on-screen warnings during active calls
- **Text-to-Speech Warnings** - Voice alerts to notify users immediately
- **Notification System** - Persistent notifications with scam detection results
- **Vibration Alerts** - Haptic feedback for critical warnings

### 📊 Analysis Pipeline
- **Multi-layer Detection** - Combines audio features, speech patterns, and AI analysis
- **Firebase Integration** - Logs scam patterns for continuous improvement
- **Confidence Scoring** - Provides probability scores for detected threats
- **Real-time Processing** - Analyzes calls as they happen

## 🏗️ Architecture

### Tech Stack
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose with Material 3
- **AI/ML**: Google Gemini AI API
- **Audio Processing**: Custom MFCC extractor
- **Speech Recognition**: Android Speech Recognizer
- **Backend**: Firebase (Firestore, Analytics, Messaging)
- **Background Processing**: WorkManager & Foreground Services

### Project Structure
```
app/src/main/java/com/kuldeep/aicallguardian/
├── audio/
│   ├── AudioRecorderEngine.kt      # Real-time audio recording
│   └── MfccExtractor.kt            # Audio feature extraction
├── ml/
│   ├── AnalysisPipeline.kt         # Orchestrates detection flow
│   ├── GeminiAnalyzer.kt           # AI-powered scam detection
│   └── SpeechRecognitionHelper.kt  # Speech-to-text conversion
├── model/
│   └── AnalysisResult.kt           # Data models
├── service/
│   ├── CallMonitorService.kt       # Background monitoring service
│   └── CallStateReceiver.kt        # Call state broadcast receiver
├── overlay/
│   └── OverlayAlertWindow.kt       # On-screen alert system
├── notification/
│   └── NotificationHelper.kt       # Notification management
├── firebase/
│   └── FirebaseLogger.kt           # Cloud logging
├── tts/
│   └── TtsHelper.kt                # Text-to-speech engine
├── ui/
│   ├── MainScreen.kt               # Main UI
│   └── theme/                      # App theming
└── worker/
    └── ModelUpdateWorker.kt        # Background model updates
```

## 🚀 Getting Started

### Prerequisites
- Android Studio Hedgehog | 2023.1.1 or newer
- Android SDK 31 (Android 12) or higher
- Kotlin 1.9.22
- Gradle 8.2.2

### Installation

1. **Clone the repository**
```bash
git clone https://github.com/utkarsh1303803/SCAM-CALL-DETECTOR.git
cd SCAM-CALL-DETECTOR
```

2. **Set up Firebase**
   - Create a new project in [Firebase Console](https://console.firebase.google.com/)
   - Download `google-services.json`
   - Place it in `app/` directory

3. **Configure Gemini API**
   - Get your API key from [Google AI Studio](https://makersuite.google.com/app/apikey)
   - Create `local.properties` in the root directory:
```properties
GEMINI_API_KEY=your_api_key_here
sdk.dir=C\:\\Users\\YourUsername\\AppData\\Local\\Android\\Sdk
```

4. **Build the project**
```bash
./gradlew build
```

5. **Run on device**
   - Connect your Android device (API 31+)
   - Enable USB debugging
   - Click Run in Android Studio

## 📱 Permissions Required

The app requires the following permissions to function:

- `RECORD_AUDIO` - Record call audio for analysis
- `READ_PHONE_STATE` - Detect incoming/outgoing calls
- `SYSTEM_ALERT_WINDOW` - Display overlay alerts
- `POST_NOTIFICATIONS` - Send scam detection notifications
- `FOREGROUND_SERVICE` - Run background monitoring
- `INTERNET` - Connect to Gemini AI and Firebase
- `RECEIVE_BOOT_COMPLETED` - Auto-start on device boot

## 🔒 Privacy & Security

- **On-device Processing** - Audio analysis happens locally
- **Encrypted Communication** - All API calls use HTTPS
- **No Data Storage** - Call recordings are not permanently stored
- **Firebase Security** - Logs are anonymized and encrypted
- **User Control** - Easy to enable/disable monitoring

## 🎯 How It Works

1. **Call Detection** - `CallStateReceiver` detects incoming calls
2. **Service Activation** - `CallMonitorService` starts in foreground
3. **Audio Capture** - `AudioRecorderEngine` records call audio
4. **Feature Extraction** - `MfccExtractor` analyzes audio patterns
5. **Speech Recognition** - Converts speech to text in real-time
6. **AI Analysis** - `GeminiAnalyzer` evaluates conversation for scam indicators
7. **Alert Generation** - `OverlayAlertWindow` shows warnings if threat detected
8. **Logging** - Results logged to Firebase for analysis

## 🛠️ Configuration

### Customizing Detection Sensitivity

Edit `AnalysisPipeline.kt` to adjust detection thresholds:

```kotlin
private const val SCAM_THRESHOLD = 0.7  // 70% confidence required
private const val ANALYSIS_INTERVAL = 5000L  // Analyze every 5 seconds
```

### Modifying Alert Behavior

Update `OverlayAlertWindow.kt` for custom alerts:

```kotlin
private const val ALERT_DURATION = 10000L  // Show alert for 10 seconds
private const val VIBRATION_PATTERN = longArrayOf(0, 500, 200, 500)
```

## 📊 Dependencies

```kotlin
// Core
androidx.compose:compose-bom:2024.02.00
androidx.core:core-ktx:1.12.0

// AI/ML
com.google.ai.client.generativeai:generativeai:0.5.0

// Firebase
com.google.firebase:firebase-bom:32.7.4

// Background Processing
androidx.work:work-runtime-ktx:2.9.0
```

## 🤝 Contributing

Contributions are welcome! Please follow these steps:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## 📝 License

This project is licensed under the MIT License - see the LICENSE file for details.

## 👨‍💻 Developer

**Utkarsh Singh**
- GitHub: [@utkarsh1303803](https://github.com/utkarsh1303803)

## 🙏 Acknowledgments

- Google Gemini AI for powerful language understanding
- Firebase for robust backend infrastructure
- Android Open Source Project for excellent documentation
- The open-source community for inspiration

## 📧 Support

For issues, questions, or suggestions:
- Open an issue on [GitHub Issues](https://github.com/utkarsh1303803/SCAM-CALL-DETECTOR/issues)
- Contact: utkarsh1303803@github.com

## 🔮 Future Enhancements

- [ ] Multi-language support
- [ ] Caller ID database integration
- [ ] Machine learning model training on device
- [ ] Community-reported scam patterns
- [ ] Call recording playback for review
- [ ] Integration with contact app
- [ ] Advanced audio fingerprinting
- [ ] SMS scam detection

---

**⚠️ Disclaimer**: This app is designed to assist in identifying potential scam calls but should not be relied upon as the sole method of protection. Always use caution when receiving calls from unknown numbers.

**Made with ❤️ in India**
