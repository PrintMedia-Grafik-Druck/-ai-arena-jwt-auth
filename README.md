# AI Arena - Contestant Application

AI Arena is the contestant-facing application for the AI Competition platform, where participants use AI-assisted code generation to solve programming challenges in real-time contests.

## Table of Contents
1. [Overview](#overview)
2. [Technology Stack](#technology-stack)
3. [Prerequisites](#prerequisites)
4. [Quick Start](#quick-start)
5. [Building the Application](#building-the-application)
6. [Configuration](#configuration)
7. [Deployment](#deployment)
8. [Usage](#usage)
9. [API Endpoints](#api-endpoints)
10. [Troubleshooting](#troubleshooting)
11. [Development Workflow](#development-workflow)

---

## Overview

AI Arena provides an interactive web interface where contestants:
- Interact with AI (Google Gemini) to generate code solutions
- View and explore problem structures
- Submit code for testing and scoring
- Track their progress and scores in real-time

The application integrates Google Gemini AI for code generation and provides a complete contest management system for administrators.

**GitHub Repository:** https://github.com/topcoder-platform/ai-arena

---

## Technology Stack

- **Java 17** - Backend runtime and compilation
- **Maven 3.6+** - Build tool and dependency management
- **Jersey (JAX-RS)** - REST API framework
- **JavaScript (ES6+)** - Frontend code
- **Node.js v18.17.0** - Managed by frontend-maven-plugin for testing
- **npm 9.6.7** - Managed by frontend-maven-plugin for testing
- **Jest** - JavaScript testing framework
- **Apache Tomcat 9.0+** - Application server
- **Google Gemini API** - AI code generation

---

## Prerequisites

### Required Software

| Software | Version | Installation |
|----------|---------|--------------|
| **Java JDK** | 17 | [Adoptium](https://adoptium.net/temurin/releases/?version=17) |
| **Maven** | 3.6+ | [Apache Maven](https://maven.apache.org/download.cgi) |
| **Apache Tomcat** | 9.0+ | [Apache Tomcat 9](https://tomcat.apache.org/download-90.cgi) |
| **Git** | Any recent version | [Git](https://git-scm.com/downloads) |

### Optional (Managed by Maven)
- Node.js v18.17.0 - Automatically installed by frontend-maven-plugin
- npm 9.6.7 - Automatically installed by frontend-maven-plugin

### System Requirements
- **OS:** Linux (recommended), macOS, or Windows
- **RAM:** Minimum 4GB, recommended 8GB
- **Disk Space:** At least 2GB free
- **Network:** Internet access for Maven dependencies and Gemini API

### API Keys

You'll need a **Google Gemini API key**. Get one from [Google AI Studio](https://aistudio.google.com/app/apikey).

---

## Quick Start

```bash
# Clone the repository
git clone https://github.com/topcoder-platform/ai-arena.git
cd ai-arena

# Build the application
mvn clean package

# Deploy to Tomcat
sudo cp target/vibe-coder-poc.war /opt/tomcat9/webapps/

# Start Tomcat
sudo systemctl start tomcat9

# Access the application
# Open http://localhost:8080/vibe-coder-poc/arena.html
```

For detailed setup instructions, see the [Configuration](#configuration) and [Deployment](#deployment) sections below.

---

## Building the Application

### Standard Build

```bash
cd ai-arena

# Full build with tests
mvn clean package

# Expected output: target/vibe-coder-poc.war
```

### Skip Tests (if needed)

```bash
mvn clean package -DskipTests
```

### What Happens During Build

1. Maven downloads Java dependencies
2. frontend-maven-plugin installs Node.js v18.17.0 and npm 9.6.7
3. npm installs JavaScript dependencies (Jest, Babel)
4. Jest runs JavaScript unit tests
5. JUnit runs Java unit tests
6. WAR file is packaged with all resources

### Build Troubleshooting

**Problem:** Maven cannot download dependencies
```bash
# Clear local repository and retry
mvn dependency:purge-local-repository
mvn clean install
```

**Problem:** Node.js installation fails
```bash
# Clear Maven cache for frontend plugin
rm -rf ~/.m2/repository/com/github/eirslett/
mvn clean package
```

**Problem:** Jest tests fail
```bash
# Skip frontend tests temporarily
mvn clean package -DskipTests
```

---

## Configuration

### Data Directory Configuration

AI Arena uses **ArenaConfig.java** to manage data storage paths with configurable, OS-aware defaults.

#### Configuration Priority (Highest to Lowest)

1. **System Properties:** `-Darena.data.root=/path/to/arena`
2. **Environment Variables:** `ARENA_DATA_ROOT=/path/to/arena`
3. **Properties File:** `arena.properties` in classpath
4. **OS-Specific Defaults:** Automatic fallback

#### Default Data Locations

**Linux/Unix:**
- Default: `/var/lib/arena`
- Fallback: `~/arena` (if `/var/lib` not writable)

**macOS:**
- Default: `~/Library/Application Support/arena`

**Windows:**
- Default: `%USERPROFILE%\AppData\Local\arena`

#### Directory Structure

The application automatically creates:
```
{dataRoot}/
├── contests/      # Contest data
├── permanent/     # Permanent user data
└── problems/      # Problem metadata
```

#### Configuration Options

**Option 1: Use Defaults (Recommended for Development)**

No configuration needed! Directories are created automatically on first run.

**Option 2: Environment Variables (Recommended for Production)**

```bash
# Linux/macOS - Add to /opt/tomcat9/bin/setenv.sh
export ARENA_DATA_ROOT=/path/to/your/arena

# Windows - Create C:\tomcat9\bin\setenv.bat
set ARENA_DATA_ROOT=C:\arena-data
```

**Option 3: System Properties**

```bash
# Linux/macOS - Add to /opt/tomcat9/bin/setenv.sh
export CATALINA_OPTS="$CATALINA_OPTS -Darena.data.root=/path/to/arena"

# Windows - Add to setenv.bat
set CATALINA_OPTS=%CATALINA_OPTS% -Darena.data.root=C:\arena-data
```

**Option 4: Properties File**

Create `src/main/resources/arena.properties`:

```properties
# Arena Data Directory Configuration
arena.data.root=/var/lib/arena
```

**Important:** Rebuild after modifying properties files:
```bash
mvn clean package
```

### Google Gemini API Key Configuration

**Step 1: Get an API Key**
Visit [Google AI Studio](https://aistudio.google.com/app/apikey) and create a new API key.

**Step 2: Create Properties File**

```bash
# Create resources directory if it doesn't exist
mkdir -p src/main/resources

# Create global.properties
cat > src/main/resources/global.properties << EOF
apikey=YOUR_GEMINI_API_KEY_HERE
EOF
```

**Step 3: Add to .gitignore**

```bash
echo "src/main/resources/global.properties" >> .gitignore
```

**Step 4: Rebuild**

```bash
mvn clean package
```

### Admin Interface Configuration

Configure default values for the admin interface by creating `src/main/resources/admin-config.properties`:

```properties
# Problem Source Directory
problem.source.directory=/path/to/your/problem/folder

# Test Command (platform-specific)
test.command=mvn clean package

# Default Problem Metadata
problem.name=AWS Lambda Management Challenge
problem.description=Your problem description here...

# File Mappings
targetPaths.LambdaManager.java=src/main/java/com/example/lambda
```

**Platform-Specific Examples:**

**Linux/macOS:**
```properties
problem.source.directory=/var/lib/arena-problems/lambda-warmer
test.command=mvn clean package
```

**Windows:**
```properties
problem.source.directory=C:/arena-problems/lambda-warmer
test.command=C:/apache-maven-3.9.9/bin/mvn.cmd clean package
```

---

## Deployment

### Deploy to Apache Tomcat

**Method 1: Copy WAR File (Recommended)**

**Linux (systemctl):**
```bash
# Stop Tomcat
sudo systemctl stop tomcat9

# Deploy WAR file
sudo cp target/vibe-coder-poc.war /opt/tomcat9/webapps/

# Set permissions
sudo chown tomcat:tomcat /opt/tomcat9/webapps/vibe-coder-poc.war

# Start Tomcat
sudo systemctl start tomcat9
```

**Linux (manual installation):**
```bash
/opt/tomcat9/bin/shutdown.sh
sudo cp target/vibe-coder-poc.war /opt/tomcat9/webapps/
/opt/tomcat9/bin/startup.sh
```

**macOS (Homebrew):**
```bash
brew services stop tomcat@9
TOMCAT_PATH=$(brew --prefix tomcat@9)/libexec
cp target/vibe-coder-poc.war $TOMCAT_PATH/webapps/
brew services start tomcat@9
```

**macOS (manual):**
```bash
/opt/tomcat9/bin/shutdown.sh
cp target/vibe-coder-poc.war /opt/tomcat9/webapps/
/opt/tomcat9/bin/startup.sh
```

**Windows (PowerShell as Administrator):**
```powershell
# Stop Tomcat
& "C:\tomcat9\bin\shutdown.bat"
Start-Sleep -Seconds 5

# Deploy WAR file
Copy-Item -Force target\vibe-coder-poc.war C:\tomcat9\webapps\

# Start Tomcat
& "C:\tomcat9\bin\startup.bat"
```

**Method 2: Tomcat Manager (If Enabled)**

1. Access: http://localhost:8080/manager/html
2. Scroll to "WAR file to deploy"
3. Choose `vibe-coder-poc.war` and deploy

### Verify Deployment

```bash
# Check Tomcat logs
tail -f /opt/tomcat9/logs/catalina.out

# Look for:
# INFO: Deployment of web application archive [.../vibe-coder-poc.war] has finished
```

### Verify Configuration

```bash
# Check data directory configuration
grep "Arena data root" /opt/tomcat9/logs/catalina.out

# Expected output:
# Arena data root loaded from [source]: [path]
# Arena directory structure verified at: [path]
```

---

## Usage

### Access Points

| Page | URL | Purpose |
|------|-----|---------|
| **Home** | http://localhost:8080/vibe-coder-poc/ | Landing page |
| **Arena** | http://localhost:8080/vibe-coder-poc/arena.html | Main contest interface |
| **Admin** | http://localhost:8080/vibe-coder-poc/admin.html | Contest administration |

### Admin Interface Workflow

1. **Access Admin Page:**
   ```
   http://localhost:8080/vibe-coder-poc/admin.html
   ```

2. **Create a Contest:**
   - Set contest start time (must be at least 60 seconds in future)
   - Set contest duration
   - Configure problem source directory
   - Review auto-populated problem metadata
   - Click "Create Contest"

3. **Verify Configuration:**
   - Check browser console (F12) for "Admin configuration loaded successfully"
   - Test configuration endpoint:
     ```bash
     curl http://localhost:8080/vibe-coder-poc/api/admin/config
     ```

### Arena Interface Workflow

1. **Access Arena Page:**
   ```
   http://localhost:8080/vibe-coder-poc/arena.html
   ```

2. **Interact with AI:**
   - Enter a prompt in the Gemini section
   - Click "Send Prompt"
   - View AI-generated code response

3. **View Project:**
   - Click "View Project" to explore file structure
   - Click on files to view content

4. **Submit Code:**
   - Click "Submit Code" to run tests
   - View build output and test results
   - Check score and bonuses

---

## API Endpoints

### Contestant API

**Base Path:** `/vibe-coder-poc/api/contestant`

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/contests/current` | GET | Get current active contest |
| `/problem/metadata/{contestId}` | GET | Get problem metadata |
| `/contests/{contestId}/users/{userId}/prompt` | POST | Send prompt to AI |
| `/contests/{contestId}/users/{userId}/test` | POST | Submit code for testing |

### Admin API

**Base Path:** `/vibe-coder-poc/api/admin`

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/config` | GET | Get admin configuration |
| `/current-contest` | GET | Get current contest info |
| `/contests/{contestId}/srcContents` | GET | Get source file contents |
| `/contests/{contestId}/srcFile` | POST | Get specific file content |

### Example API Calls

```bash
# Get current contest
curl http://localhost:8080/vibe-coder-poc/api/admin/current-contest

# Get admin configuration
curl http://localhost:8080/vibe-coder-poc/api/admin/config

# Get problem metadata
curl http://localhost:8080/vibe-coder-poc/api/contestant/problem/metadata/contest123
```

---

## Troubleshooting

### Build Issues

**Maven Dependency Download Fails:**
```bash
# Check internet connection, then:
mvn dependency:purge-local-repository
mvn clean install
```

**Node.js Installation Fails:**
```bash
rm -rf ~/.m2/repository/com/github/eirslett/
mvn clean package
```

**Jest Tests Fail:**
```bash
mvn clean package -DskipTests
```

### Deployment Issues

**Tomcat Doesn't Deploy WAR:**
```bash
# Check permissions
ls -la /opt/tomcat9/webapps/
sudo chown -R tomcat:tomcat /opt/tomcat9/webapps/

# Check logs
tail -f /opt/tomcat9/logs/catalina.out
```

**Port 8080 Already in Use:**
```bash
# Find process using port
sudo lsof -i :8080

# Kill process or change Tomcat port in server.xml
```

**Application Shows 404:**
```bash
# Verify WAR extracted
ls -la /opt/tomcat9/webapps/
# Should show vibe-coder-poc/ directory

# Check URL matches deployment context
```

### Runtime Issues

**"GEMINI_API_KEY is null" Error:**
```bash
# Verify global.properties in WAR
jar -tf target/vibe-coder-poc.war | grep global.properties
# Should output: WEB-INF/classes/global.properties

# If not found, rebuild:
mvn clean package
```

**Arena Directory Permission Denied:**
```bash
# Check configured directory
grep "Arena data root" /opt/tomcat9/logs/catalina.out

# Fix permissions (adjust path based on log output)
sudo chown -R tomcat:tomcat /var/lib/arena

# Or if running as your user:
sudo chown -R $USER:$USER /var/lib/arena
```

**ClassNotFoundException:**
```bash
# Clean rebuild
mvn clean
rm -rf target/
mvn package
```

### Log File Locations

**Linux:**
```bash
tail -f /opt/tomcat9/logs/catalina.out
tail -f /opt/tomcat9/logs/localhost.*.log
```

**macOS (Homebrew):**
```bash
TOMCAT_PATH=$(brew --prefix tomcat@9)/libexec
tail -f $TOMCAT_PATH/logs/catalina.out
```

**Windows (PowerShell):**
```powershell
Get-Content C:\tomcat9\logs\catalina.out -Wait -Tail 50
```

---

## UI Testing & Fallback Mode

### Mock Data System

When backend is unavailable, the UI uses **fallback mock data** to allow testing.

**Location:** `js/arena-mock.js`

**Global Control:** `js/globals.js`
```javascript
export const USE_FALLBACK = true;   // Use mock data when API fails
export const USE_FALLBACK = false;  // Let errors propagate (production)
```

### Status Bar Debug Panel

A visual debug panel for testing status bars (time, prompts, accuracy, score).

**Location:** `js/bonus-bar-mock.js`

**To Disable:**
```javascript
// In js/bonus-bar-mock.js, line 19
const DEBUG_PANEL_ENABLED = false;  // Set to false to hide panel
```

**Or remove from HTML:**
```html
<!-- Comment out this line in arena.html -->
<!-- <script type="module" src="js/bonus-bar-mock.js"></script> -->
```

### Debug Panel Features

| Button | Action |
|--------|--------|
| ▶️ Start Timer | Start contest countdown |
| ⏸️ Stop Timer | Pause timer |
| ⏱️ Expire Time | Set time to 0 (end contest) |
| 💬 Use Prompt | Decrement prompt count |
| 🧪 Run Test (75%) | Set accuracy to 75% |
| ✅ Run Test (100%) | Set accuracy to 100% |
| ➕ Add 10K Score | Add 10,000 points |
| 🎬 Demo Mode | Auto-simulate contest |
| 🔄 Reset All | Reset all states |

### Console Commands

```javascript
window.statusBarMock.startTimer()     // Start timer
window.statusBarMock.expireTime()     // End contest immediately
window.statusBarMock.usePrompt()      // Use a prompt
window.statusBarMock.runTest(85)      // Set 85% accuracy
window.statusBarMock.reset()          // Reset all
window.statusBarMock.showPanel()      // Show debug panel
window.statusBarMock.hidePanel()      // Hide debug panel
```

---

## Development Workflow

### Hot Reload for Rapid Development

```bash
# Build, deploy, and watch logs in one command
mvn clean package -DskipTests && \
sudo cp target/vibe-coder-poc.war /opt/tomcat9/webapps/ && \
tail -f /opt/tomcat9/logs/catalina.out
```

### Running Tests

```bash
# All tests
mvn test

# Java tests only
mvn test -Dtest=MavenOutputReaderTest

# JavaScript tests only
cd src/main/webapp
npm test
```

### Remote Debugging

Add to `/opt/tomcat9/bin/setenv.sh`:
```bash
export CATALINA_OPTS="$CATALINA_OPTS -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:8000"
```

Connect your IDE debugger to `localhost:8000`.

### Production Considerations

**Security:**
- Use HTTPS with SSL certificates
- Protect API endpoints with authentication
- Store Gemini API key in secure vault
- Enable Tomcat security manager

**Performance:**
- Increase heap size: `-Xmx4G`
- Enable Tomcat compression
- Use reverse proxy (nginx/Apache)

**Monitoring:**
- Enable JMX monitoring
- Set up application logging
- Monitor disk space in data directories
- Track Gemini API rate limits

### Backup

```bash
# Determine data directory location
grep "Arena data root" /opt/tomcat9/logs/catalina.out

# Backup data (adjust path to your configuration)
tar -czf arena-backup-$(date +%Y%m%d).tar.gz /var/lib/arena/

# Backup configuration
tar -czf tomcat-config-backup.tar.gz /opt/tomcat9/conf/
```

---

## Related Projects

- **ai-arena-manager:** Administrative backend for managing problems and tournaments
  - Repository: https://github.com/topcoder-platform/ai-arena-manager
  - See the ai-arena-manager README for Docker configuration and problem management

---

## Support

For issues and questions:
- Check application logs: `/opt/tomcat9/logs/catalina.out`
- Review Tomcat documentation: https://tomcat.apache.org/tomcat-9.0-doc/
- Verify Java version: `java -version`
- Verify Maven version: `mvn -version`
- Check Gemini API status: https://ai.google.dev/

---

## License

[Add license information here]


## Authentication

The AI Arena now supports Topcoder authentication for personalized user experiences.

### Features

- **Login/Logout**: Users can authenticate with their Topcoder credentials
- **Member Profile**: Display authenticated user's handle in the header
- **Token Management**: Automatic JWT token refresh before expiration
- **Secure Storage**: Tokens stored in memory only (not localStorage)

### Frontend Implementation

**File**: src/main/webapp/js/auth.js

Functions:
- initAuth(): Initialize authentication on page load
- login(): Redirect to Topcoder login
- logout(): Clear authentication and logout
- getAuthToken(): Get current JWT token
- getMemberInfo(): Decode JWT and extract member info
- updateAuthUI(): Update header based on auth state

**HTML Integration**:
- arena.html: Added auth.js script tag
- admin.html: Added auth.js script tag

### Backend Implementation

**File**: src/main/java/com/terra/vibe/arena/rest/AuthenticationResource.java

REST Endpoints:
- GET /api/auth/status: Check authentication status
- GET /api/auth/profile: Get member profile information
- POST /api/auth/refresh: Refresh JWT token
- OPTIONS /api/auth/*: CORS preflight support

**JWT Validation**: src/main/java/com/terra/vibe/arena/rest/JWTHelper.java
- Decodes and validates JWT tokens
- Checks token expiration
- Validates algorithm (RS256/HS256)
- Extracts member handle from claims

### Testing

**Backend Tests**: src/test/java/com/terra/vibe/arena/rest/AuthenticationResourceTest.java
- 9 JUnit 5 tests covering all endpoints
- Mock JWT tokens for testing
- CORS header validation

**Frontend Tests**: src/main/webapp/js/auth.test.js
- 13 Jest tests for auth.js
- JWT decode validation
- UI state management tests

Run tests with mvn test and npm test

### Configuration

**CORS**: Configured for all authentication endpoints
- Access-Control-Allow-Origin: *
- Access-Control-Allow-Methods: GET, POST, OPTIONS
- Access-Control-Allow-Headers: Authorization, Content-Type

**Token Sources**:
- Authorization header: Bearer token
- Cookie: tcjwt (V2 token support)
- URL parameter: token (for Topcoder redirect)

### Security

- Tokens stored in memory only (not localStorage or sessionStorage)
- Automatic token refresh 5 minutes before expiration
- JWT signature validation with algorithm check
- HTTPS required for production deployment

### Topcoder Integration

**Login URL**: https://accounts.topcoder.com/member?retUrl={returnUrl}

**Logout URL**: https://accounts.topcoder.com/member/logout?retUrl={returnUrl}

**Member API**: https://api.topcoder.com/v5/members/{handle}

### Development

For local development authentication works with Topcoder development environment.

Test accounts available in the challenge forum.

