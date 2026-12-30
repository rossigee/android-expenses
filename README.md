# Expense Tracker - Android App

A native Android application for real-time expense tracking with offline-first architecture. It syncs to an Odoo backend (webhook + WebDAV) or to a self-hosted RabbitMQ (AMQP) + MinIO (S3) stack, with a local Room queue, background WorkManager sync, and enterprise configuration management.

## Features

### Core Functionality
- **Offline-First Architecture**: Record expenses instantly, even without internet connection
- **Auto-Sync**: Automatically syncs when online; backend selectable between Odoo webhook (recommended) and RabbitMQ (AMQP)
- **Receipt Photos**: Capture or select photos; uploaded via WebDAV (Odoo mode) or MinIO/S3 (AMQP mode)
- **GPS Location**: Optional location tracking for expenses
- **Quick Entry**: Minimal friction point-of-purchase recording
- **Local Queue**: All transactions stored locally until successfully synced
- **Background Sync**: Periodic and immediate sync using WorkManager

### User Experience
- **Material Design 3**: Modern UI with Jetpack Compose
- **Photo Viewer**: Pinch-to-zoom and pan gestures for receipt images
- **Swipe to Delete**: Intuitive gesture-based deletion
- **Vendor Autocomplete**: Smart suggestions from common vendor list
- **Visual Sync Status**: Color-coded badges for sync state
- **Configurable Lists**: Manage payment methods and categories

### Enterprise Features
- **Configuration Import/Export**: JSON-based settings management
- **QR Code Provisioning**: Scan QR codes to auto-configure devices
- **Bulk Deployment**: Standardize settings across multiple users
- **Common Vendors**: Shared vendor list with autocomplete
- **Centralized Management**: Deploy configuration via CDN

## Architecture

### Technology Stack
- **Language**: Kotlin
- **Architecture Pattern**: MVVM with Repository pattern
- **UI Framework**: Jetpack Compose with Material Design 3
- **Local Storage**: Room (SQLite) + DataStore Preferences
- **Dependency Injection**: Hilt
- **Background Processing**: WorkManager
- **Sync backends** (selectable in Settings):
  - **Odoo webhook + WebDAV** — posts expenses to Odoo's `mobile_expense_capture` module (JSON over HTTPS with a bearer API key); receipt photos upload via WebDAV to the same server
  - **RabbitMQ (AMQP 0.9.1) + MinIO (S3-compatible)** — legacy self-hosted pipeline
- **Message Queue**: RabbitMQ (AMQP 0.9.1, AMQP backend)
- **Object Storage**: MinIO (S3-compatible, MinIO backend)
- **Image Loading**: Coil
- **Barcode Scanning**: ML Kit
- **Serialization**: Gson

### Project Structure

```
expenses/
├── data/
│   ├── local/
│   │   ├── dao/
│   │   │   ├── ExpenseDao.kt
│   │   │   ├── ImageUploadDao.kt
│   │   │   ├── PaymentMethodDao.kt
│   │   │   └── CategoryDao.kt
│   │   ├── entity/
│   │   │   ├── Expense.kt
│   │   │   ├── ImageUpload.kt
│   │   │   ├── PaymentMethod.kt
│   │   │   └── Category.kt
│   │   ├── ExpenseDatabase.kt
│   │   ├── SettingsDataStore.kt
│   │   └── CommonVendorsDataStore.kt
│   ├── model/
│   │   └── AppConfiguration.kt
│   ├── remote/
│   │   ├── AmqpClient.kt
│   │   └── S3Client.kt
│   └── repository/
│       ├── ExpenseRepository.kt
│       ├── PaymentMethodRepository.kt
│       └── CategoryRepository.kt
├── presentation/
│   ├── ui/
│   │   ├── ExpenseListScreen.kt
│   │   ├── AddExpenseScreen.kt
│   │   ├── ExpenseDetailScreen.kt
│   │   ├── SettingsScreen.kt
│   │   ├── ConfigManagementScreen.kt
│   │   └── QRScannerScreen.kt
│   └── viewmodel/
│       ├── ExpenseViewModel.kt
│       ├── SettingsViewModel.kt
│       ├── PaymentMethodViewModel.kt
│       ├── CategoryViewModel.kt
│       ├── ConfigViewModel.kt
│       └── VendorViewModel.kt
├── worker/
│   ├── SyncWorker.kt
│   └── ImageUploadWorker.kt
├── util/
│   └── ConfigurationManager.kt
└── di/
    ├── DatabaseModule.kt
    └── NetworkModule.kt
```

## Setup

### Prerequisites

- Android Studio Hedgehog or later
- Android SDK 26+ (Android 8.0 Oreo)
- An Odoo instance with the `mobile_expense_capture` module (webhook backend), or
- RabbitMQ server (AMQP backend) and MinIO server (receipt storage, AMQP backend)

### Manual Configuration

Configure settings directly in the app:

1. **Settings → Webhook** (Odoo backend): webhook URL, authorization header (`Bearer <api-key>`), WebDAV endpoint and credentials
2. **Settings → AMQP** (RabbitMQ backend): broker connection details
3. **Settings → MinIO** (AMQP backend): object storage configuration

Tip: the fastest setup on Odoo is **Settings → QR scan** with the pairing code from the Odoo web UI (Mobile Expenses → Scan to configure). It fills in the webhook and WebDAV settings, including the API credential.
3. **Settings → Payment Methods**: Add/edit payment types
4. **Settings → Categories**: Add/edit expense categories

### Configuration File Import

Create a JSON configuration file (see [Configuration Format](docs/configuration.md)):

```json
{
  "version": "1.0",
  "amqp": {
    "host": "rabbitmq.example.com",
    "port": 5672,
    "username": "expenses",
    "password": "secure_password",
    "virtualHost": "/",
    "exchange": "expenses",
    "routingKey": "expense.created",
    "useSsl": true
  },
  "s3": {
    "endpoint": "minio.example.com:9000",
    "region": "us-east-1",
    "bucket": "expense-receipts",
    "accessKey": "your_access_key",
    "secretKey": "your_secret_key",
    "useSsl": true
  },
  "paymentMethods": [
    { "name": "Cash", "sortOrder": 0, "isActive": true },
    { "name": "Credit Card", "sortOrder": 1, "isActive": true },
    { "name": "Debit Card", "sortOrder": 2, "isActive": true }
  ],
  "categories": [
    { "name": "Food & Dining", "sortOrder": 0, "isActive": true },
    { "name": "Transportation", "sortOrder": 1, "isActive": true },
    { "name": "Entertainment", "sortOrder": 2, "isActive": true }
  ],
  "commonVendors": [
    "Starbucks",
    "Amazon",
    "Uber"
  ]
}
```

Import via:
- **Settings → Config → Import from File**
- **Settings → Config → Scan QR Code** (for URL-based configs)

### QR Code Deployment

For enterprise deployment:

1. Host configuration JSON at HTTPS URL
2. Generate QR code containing the URL
3. Users scan QR code in app to auto-configure

## Usage

### Adding an Expense

1. Tap the **+** button
2. Enter amount (required)
3. Select payment method (required)
4. Optionally add:
   - Category
   - Vendor (with autocomplete suggestions)
   - Description
   - GPS location
   - Receipt photo
5. Tap **Save Expense**

### Managing Expenses

- **View Details**: Tap any expense card
- **Edit**: Click fields in detail view to modify
- **Delete**: Swipe expense left and confirm
- **Add Photo**: Camera icon in detail view
- **View Receipt**: Tap photo to zoom/pan

### Sync Status

- Green badge: Successfully synced
- Amber badge: Pending sync
- Header shows unsynced count
- Auto-sync every 15 minutes when online

## Data Model

### Expense Entity

```kotlin
@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val amount: Double,
    val currency: String = "USD",
    val timestamp: Long = System.currentTimeMillis(),
    val paymentMethod: String,
    val category: String? = null,
    val merchant: String? = null,
    val description: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationAddress: String? = null,
    val receiptPhotoPath: String? = null,
    val isSynced: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val syncedAt: Long? = null,
    val syncAttempts: Int = 0,
    val lastSyncError: String? = null
)
```

### Odoo Webhook Payload

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "amount": 42.50,
  "currency": "USD",
  "timestamp": 1735689600000,
  "paymentMethod": "Credit Card",
  "category": "Food & Dining",
  "merchant": "Starbucks",
  "description": "Morning coffee",
  "createdAt": 1735689600000,
  "syncedAt": null,
  "syncAttempts": 0
}
```
POSTed to `/mobile_expenses/webhook` with `Authorization: Bearer <api-key>`. Receipts are uploaded over WebDAV to `<webdav-url>/receipts/<expense-id>/<filename>` (typically `https://<odoo-host>/mobile_expenses/dav/receipts/...`). Pairing is done by scanning the QR code from Odoo (Settings → Mobile Expenses → Scan to configure), which delivers webhook + WebDAV settings at `/mobile_expenses/pair/<token>`.

### AMQP Message Format

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "amount": 42.50,
  "currency": "USD",
  "timestamp": 1234567890000,
  "paymentMethod": "Credit Card",
  "category": "Food & Dining",
  "merchant": "Starbucks",
  "description": "Morning coffee",
  "latitude": 40.7128,
  "longitude": -74.0060,
  "isSynced": true,
  "createdAt": 1234567890000,
  "syncedAt": 1234567891000
}
```

## Permissions

### Required
- **INTERNET**: sync connectivity (Odoo webhook/WebDAV, or AMQP/MinIO)
- **ACCESS_NETWORK_STATE**: Sync connectivity detection

### Optional
- **CAMERA**: Receipt photo capture
- **ACCESS_FINE_LOCATION**: GPS location tracking
- **ACCESS_COARSE_LOCATION**: Approximate location

## Security Considerations

- **TLS/SSL**: Use HTTPS endpoints in production (the webhook backend requires them for QR pairing); enable `useSsl` for AMQP/S3 when self-hosting
- **HTTPS Only**: QR code URLs must use HTTPS
- **Configuration Validation**: Import checks structure and required fields
- **Secure Storage**: Use environment-specific credentials
- **No Auto-Backup**: `allowBackup` is disabled and all backup/device-transfer domains are excluded; nothing leaves the device via Android backup
- **ProGuard**: Code obfuscation in release builds

## Build and Release

### Debug Build
```bash
./gradlew assembleDebug
```

### Release Build
```bash
./gradlew assembleRelease
```

### Run Tests
```bash
./gradlew test
./gradlew connectedAndroidTest
```

## Configuration Management

See [docs/configuration.md](docs/configuration.md) for:
- JSON schema details
- Validation rules
- Import/export workflows
- QR code generation
- Enterprise deployment strategies

## Troubleshooting

### Sync Issues
- In webhook mode: verify the webhook URL and authorization header in Settings → Webhook (the QR pairing flow sets both), and check Settings → Sync shows "webhook"
- In AMQP mode: verify broker credentials in Settings → AMQP
- Check network connectivity
- Review sync error in expense details

### Photo Upload Issues
- Verify MinIO credentials in Settings → MinIO
- Check bucket exists and is accessible
- Ensure network connectivity

### Configuration Import Errors
- Validate JSON structure against schema
- Check required fields are present
- Ensure port numbers are 1-65535
- Verify HTTPS for QR code URLs

## License

MIT License

Copyright (c) 2025

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
