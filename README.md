# ShieldVision Pro - AI-Powered Surveillance System

A comprehensive, full-stack AI surveillance platform featuring real-time threat detection, multi-camera management, and cross-platform accessibility through web and mobile interfaces.

##  Architecture Overview

ShieldVision Pro consists of two main components:

1. **Backend Server** (`shieldvision_backend/`) - Flask-based web application with AI processing
2. **Android Mobile App** (`ShieldVisionPro_Android/`) - Native Android client built with Jetpack Compose

##  Key Features

### AI Detection Capabilities
- **Intrusion Detection** - YOLOv8-based person detection with ROI filtering
- **Fire Detection** - Specialized fire detection model
- **Violence Detection** - Advanced violence recognition system
- **Real-time Processing** - Multi-camera concurrent streaming with GPU acceleration

### User Management
- **Role-based Access Control** - Admin and User roles with different permissions
- **Bulk User Import** - CSV-based user creation for enterprise deployment
- **Camera Assignment** - Granular camera access control per user

### Real-time Features
- **Live Video Streaming** - MJPEG streams with low latency
- **Server-Sent Events (SSE)** - Real-time alert notifications
- **Interactive ROI Drawing** - Define detection zones per camera per model
- **Alert Management** - Comprehensive alert logging and filtering

### Cross-Platform Access
- **Web Interface** - Responsive web dashboard for admin and users
- **Android Mobile App** - Native mobile client with full feature parity
- **RESTful API** - Complete API for third-party integrations

##  Project Structure

```
ShieldVision/
├── shieldvision_backend/           # Flask Backend Server
│   ├── app/
│   │   ├── api/                   # REST API endpoints
│   │   │   ├── auth.py           # Authentication & user management
│   │   │   ├── cameras.py        # Camera CRUD & streaming
│   │   │   ├── alerts.py         # Alert management & SSE
│   │   │   ├── pages.py          # Web UI routes
│   │   │   └── gpu.py            # GPU status monitoring
│   │   ├── models/
│   │   │   └── database.py       # SQLAlchemy models
│   │   ├── services/
│   │   │   ├── stream_service.py # AI inference & video processing
│   │   │   ├── alert_service.py  # Real-time alert broadcasting
│   │   │   └── model_registry.py # AI model management
│   │   ├── static/               # CSS, JS, sounds
│   │   └── templates/            # HTML templates
│   ├── models/                   # AI model weights (.pt files)
│   ├── uploads/                  # Alert snapshots
│   ├── config.py                 # Application configuration
│   ├── run.py                    # Application entry point
│   └── requirements.txt          # Python dependencies
│
└── ShieldVisionPro_Android/       # Android Mobile App
    ├── app/src/main/java/com/shieldvision/pro/
    │   ├── data/
    │   │   ├── model/            # Data models & DTOs
    │   │   ├── remote/           # API client & networking
    │   │   └── repository/       # Data repositories
    │   ├── di/                   # Dependency injection
    │   ├── ui/
    │   │   ├── admin/           # Admin screens
    │   │   ├── auth/            # Login screen
    │   │   ├── user/            # User screens
    │   │   └── theme/           # UI theming
    │   └── utils/               # Utilities & session management
    ├── build.gradle.kts         # Build configuration
    └── gradle/libs.versions.toml # Dependency versions
```

##  Backend Setup

### Prerequisites
- Python 3.10+
- PostgreSQL 14+
- NVIDIA GPU (optional, for faster inference)

### Installation Steps

1. **Database Setup**
```sql
CREATE DATABASE shieldvision;
```

2. **Environment Setup**
```bash
cd shieldvision_backend
python -m venv venv
venv\Scripts\activate  # Windows
# source venv/bin/activate  # Linux/Mac
```

3. **Install Dependencies**
```bash
pip install -r requirements.txt
```

4. **Configuration**
```bash
copy .env.example .env
# Edit .env with your database credentials
```

5. **AI Models**
Place your trained model files in the `models/` directory:
- `yolov8n.pt` - Intrusion detection
- `fire_detect_model.pt` - Fire detection  
- `violence_detection.pt` - Violence detection

6. **Run Application**
```bash
python run.py
```

Access the web interface at: `http://localhost:5001`

### Default Credentials
- **Username:** admin
- **Password:** admin123

##  Android App Setup

### Prerequisites
- Android Studio Hedgehog or newer
- JDK 17
- Android SDK API 26+ (minimum) / API 36 (target)

### Installation Steps

1. **Open Project**
```bash
cd ShieldVisionPro_Android
# Open in Android Studio
```

2. **Configure Backend URL**
Edit `app/build.gradle.kts` debug configuration:
```kotlin
debug {
    buildConfigField("String", "BASE_URL", "\"http://YOUR_SERVER_IP:5001\"")
}
```

3. **Build & Install**
- Build the project in Android Studio
- Install on device/emulator
- Ensure device can reach the backend server

### Key Android Features
- **Jetpack Compose UI** - Modern declarative UI framework
- **Hilt Dependency Injection** - Clean architecture with DI
- **Retrofit + OkHttp** - Robust networking with SSE support
- **Material 3 Design** - Modern Material Design implementation
- **Real-time Updates** - SSE integration for live alerts

## 🔧 Configuration

### Backend Configuration (`config.py`)
```python
# Database
SQLALCHEMY_DATABASE_URI = 'postgresql://user:pass@localhost:5432/shieldvision'

# Security
SECRET_KEY = 'your-secret-key'
JWT_SECRET_KEY = 'your-jwt-secret'

# File Limits
CSV_MAX_BYTES = 1 * 1024 * 1024  # 1MB
MAX_CONTENT_LENGTH = 500 * 1024 * 1024  # 500MB

# Rate Limiting
RATELIMIT_DEFAULT = '1000 per day;200 per hour;60 per minute'
```

### Android Configuration
- **Network Security:** Configured for HTTP in debug builds
- **Permissions:** Internet and network state access
- **Build Variants:** Debug and release configurations

## 🔌 API Reference

### Authentication
- `POST /api/login` - User authentication
- `POST /api/logout` - Session termination

### User Management
- `GET /api/users` - List users (admin only)
- `POST /api/users` - Create user (admin only)
- `POST /api/users/bulk` - Bulk CSV import (admin only)
- `DELETE /api/users/<id>` - Delete user (admin only)

### Camera Management
- `GET /api/cameras` - List cameras
- `POST /api/cameras` - Create camera (admin only)
- `PUT /api/cameras/<id>` - Update camera (admin only)
- `DELETE /api/cameras/<id>` - Delete camera (admin only)
- `POST /api/cameras/<id>/assign` - Assign users to camera
- `POST /api/cameras/<id>/roi` - Set ROI for detection model
- `POST /api/cameras/<id>/stream/start` - Start AI processing
- `POST /api/cameras/<id>/stream/stop` - Stop AI processing
- `GET /api/cameras/<id>/feed` - MJPEG video stream

### Alert Management
- `GET /api/alerts` - Get alerts with filtering
- `GET /api/events` - SSE stream for all alerts
- `GET /api/events/camera/<id>` - SSE stream for specific camera

### System Monitoring
- `GET /api/gpu/status` - GPU utilization and memory info

##  Database Schema

```sql
-- Users table
users (
    id SERIAL PRIMARY KEY,
    username VARCHAR(80) UNIQUE NOT NULL,
    email VARCHAR(120) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) DEFAULT 'user',
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Cameras table
cameras (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    rtsp_url VARCHAR(500) NOT NULL,
    location VARCHAR(200),
    is_active BOOLEAN DEFAULT true,
    created_by INTEGER REFERENCES users(id),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Alerts table
alerts (
    id SERIAL PRIMARY KEY,
    camera_id INTEGER REFERENCES cameras(id) ON DELETE CASCADE,
    alert_type VARCHAR(50) NOT NULL,
    confidence FLOAT,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    snapshot_path VARCHAR(500),
    roi_triggered BOOLEAN DEFAULT false
);

-- User-Camera mapping (many-to-many)
user_camera_mapping (
    user_id INTEGER REFERENCES users(id) ON DELETE CASCADE,
    camera_id INTEGER REFERENCES cameras(id) ON DELETE CASCADE,
    assigned_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    assigned_by INTEGER REFERENCES users(id),
    PRIMARY KEY (user_id, camera_id)
);

-- Camera-Model mapping (AI models per camera)
camera_model_mapping (
    id SERIAL PRIMARY KEY,
    camera_id INTEGER REFERENCES cameras(id) ON DELETE CASCADE,
    model_type VARCHAR(50) NOT NULL,
    roi JSON,  -- [x1, y1, x2, y2] normalized coordinates
    is_enabled BOOLEAN DEFAULT true
);
```

##  Deployment

### Production Considerations

**Backend:**
- Use PostgreSQL with connection pooling
- Configure Redis for rate limiting and SSE scaling
- Set up reverse proxy (nginx) for static files
- Use WSGI server (gunicorn) instead of Flask dev server
- Enable SSL/TLS certificates
- Configure proper logging and monitoring

**Android:**
- Build release APK with ProGuard enabled
- Configure proper backend URL for production
- Set up proper signing configuration
- Test on various Android versions and screen sizes

### Docker Deployment (Optional)
```dockerfile
# Example Dockerfile for backend
FROM python:3.10-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install -r requirements.txt
COPY . .
EXPOSE 5001
CMD ["gunicorn", "--bind", "0.0.0.0:5001", "run:app"]
```

##  Security Features

- **JWT Authentication** - Secure token-based authentication
- **Role-based Access Control** - Admin/User permission separation
- **Rate Limiting** - API endpoint protection
- **Input Validation** - SQL injection and XSS prevention
- **Secure Headers** - CSRF and security header configuration
- **Network Security** - Android network security configuration

##  Performance & Scalability

### AI Processing
- **Multi-threading** - Each camera runs in separate thread
- **GPU Acceleration** - CUDA support for faster inference
- **Frame Skipping** - Process every 3rd frame to reduce load
- **Model Caching** - AI models loaded once and reused
- **Alert Cooldown** - 5-second cooldown prevents spam

### Database Optimization
- **Indexed Queries** - Optimized database indexes
- **Connection Pooling** - Efficient database connections
- **Bulk Operations** - CSV import with batch processing

### Real-time Features
- **SSE Broadcasting** - Efficient real-time communication
- **MJPEG Streaming** - Low-latency video streaming
- **Client-side Caching** - Reduced server load

##  Troubleshooting

### Common Issues

**Backend:**
- **Database Connection:** Verify PostgreSQL is running and credentials are correct
- **Model Loading:** Ensure `.pt` files are in the `models/` directory
- **RTSP Streams:** Test camera URLs with VLC or similar player
- **GPU Issues:** Check CUDA installation and compatibility

**Android:**
- **Network Connectivity:** Ensure device can reach backend server
- **SSL Issues:** Configure network security for HTTP in debug builds
- **Build Errors:** Verify JDK 17 and Android SDK are properly installed

### Logging
- Backend logs are printed to console
- Android logs available via Logcat in Android Studio
- Enable debug mode for detailed logging

##  Contributing

1. Fork the repository
2. Create feature branch (`git checkout -b feature/amazing-feature`)
3. Commit changes (`git commit -m 'Add amazing feature'`)
4. Push to branch (`git push origin feature/amazing-feature`)
5. Open Pull Request

##  License

This project is licensed under the MIT License - see the LICENSE file for details.

##  Support

For support and questions:
- Create an issue in the GitHub repository
- Check the troubleshooting section above
- Review the API documentation for integration help

---

**ShieldVision Pro** - Intelligent surveillance for the modern world 
