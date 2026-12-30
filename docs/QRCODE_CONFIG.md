# QR Code Configuration Format

This document specifies the QR code format for the Expense Tracker app. Other applications can use this specification to generate QR codes that provision the app with configuration.

## Overview

The app supports two QR code formats:

| Format | Content | Use Case |
|--------|---------|----------|
| **URL** (Recommended) | HTTPS URL pointing to JSON config | Large configs, enterprise deployment |
| **Embedded** | Raw JSON configuration | Small configs, offline provisioning |

---

## Format 1: URL (Recommended)

### QR Code Content
The QR code contains a valid HTTPS URL that returns the configuration JSON.

```
https://company.com/configs/expense-config.json
```

### Server Requirements
- URL must start with `https://` (HTTP not allowed)
- Server must return `Content-Type: application/json`
- Response must be valid JSON matching the schema
- Certificate must be valid (not self-signed)

### Generating

**Python:**
```python
import qrcode
url = "https://your-server.com/config/expenses.json"
qr = qrcode.make(url)
qr.save("qr_code.png")
```

**Command Line:**
```bash
qrencode -o expense_qr.png "https://your-server.com/config/expenses.json"
```

---

## Format 2: Embedded JSON

### QR Code Content
The QR code contains the raw JSON configuration (no URL). Use only for small configurations.

**Limitation:** QR codes have capacity limits. Ensure total JSON is under ~2KB for reliable scanning.

### Generating

**Python:**
```python
import json
import qrcode

config = {
    "version": "1.0",
    "syncBackend": "amqp",
    "amqp": { ... },
    "s3": { ... },
    "paymentMethods": [...],
    "categories": [...],
    "commonVendors": [...]
}

qr = qrcode.make(json.dumps(config))
qr.save("config_qr.png")
```

---

## JSON Schema (Version 1.0)

```json
{
  "version": "1.0",
  "syncBackend": "amqp | webhook",
  "amqp": {
    "host": "string",
    "port": 5672,
    "username": "string",
    "password": "string",
    "virtualHost": "/",
    "exchange": "expenses",
    "routingKey": "expense.created",
    "useSsl": true
  },
  "s3": {
    "endpoint": "string",
    "region": "us-east-1",
    "bucket": "string",
    "accessKey": "string",
    "secretKey": "string",
    "useSsl": true
  },
  "webhook": {
    "url": "https://api.example.com/expenses",
    "authHeader": "Bearer token...",
    "retryCount": 3
  },
  "webdav": {
    "url": "https://storage.example.com/dav",
    "username": "string",
    "password": "string"
  },
  "paymentMethods": [
    { "name": "Cash", "sortOrder": 0, "isActive": true }
  ],
  "categories": [
    { "name": "Food & Dining", "sortOrder": 0, "isActive": true }
  ],
  "commonVendors": ["Starbucks", "Amazon"]
}
```

### Field Details

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `version` | string | Yes | Must be "1.0" |
| `syncBackend` | string | No | "amqp" (default) or "webhook" |
| `amqp` | object | Conditional | Required if syncBackend is "amqp" |
| `s3` | object | Conditional | Required if syncBackend is "amqp" |
| `webhook` | object | Conditional | Required if syncBackend is "webhook" |
| `webdav` | object | Conditional | Required if syncBackend is "webhook" |
| `paymentMethods` | array | Yes | At least 1 item |
| `categories` | array | Yes | At least 1 item |
| `commonVendors` | array | No | Vendor autocomplete list |

### AMQP Object

| Field | Type | Required | Default |
|-------|------|----------|---------|
| `host` | string | Yes | - |
| `port` | integer | Yes | 5672 |
| `username` | string | Yes | - |
| `password` | string | Yes | - |
| `virtualHost` | string | No | "/" |
| `exchange` | string | Yes | - |
| `routingKey` | string | Yes | - |
| `useSsl` | boolean | No | false |

### S3 Object

| Field | Type | Required | Default |
|-------|------|----------|---------|
| `endpoint` | string | No | "" |
| `region` | string | No | "us-east-1" |
| `bucket` | string | No | "" |
| `accessKey` | string | No | "" |
| `secretKey` | string | No | "" |
| `useSsl` | boolean | No | true |

### Webhook Object

| Field | Type | Required | Default |
|-------|------|----------|---------|
| `url` | string | Yes | - |
| `authHeader` | string | Yes | - |
| `retryCount` | integer | No | 3 |

### WebDAV Object

| Field | Type | Required | Default |
|-------|------|----------|---------|
| `url` | string | Yes | - |
| `username` | string | Yes | - |
| `password` | string | Yes | - |

---

## Sync Backend Options

### AMQP + MinIO (Default)
Traditional backend using RabbitMQ for messages and MinIO/S3 for attachments.

```json
{
  "version": "1.0",
  "syncBackend": "amqp",
  "amqp": { "host": "rabbitmq.company.com", ... },
  "s3": { "endpoint": "minio.company.com:9000", ... }
}
```

### Webhook + WebDAV
Alternative backend using HTTP endpoints for messages and attachments.

```json
{
  "version": "1.0",
  "syncBackend": "webhook",
  "webhook": { "url": "https://api.company.com/expenses", "authHeader": "Bearer xyz" },
  "webdav": { "url": "https://storage.company.com/dav", "username": "user", "password": "pass" }
}
```

---

## Complete Examples

### Example 1: AMQP Backend (URL format QR)
QR contains: `https://config.company.com/expenses.json`

```json
{
  "version": "1.0",
  "syncBackend": "amqp",
  "amqp": {
    "host": "rabbitmq.company.com",
    "port": 5671,
    "username": "expense_app",
    "password": "SecureP@ss123",
    "virtualHost": "/production",
    "exchange": "expenses",
    "routingKey": "expense.created",
    "useSsl": true
  },
  "s3": {
    "endpoint": "minio.company.com:9000",
    "region": "us-east-1",
    "bucket": "receipts",
    "accessKey": "AKIAIOSFODNN7EXAMPLE",
    "secretKey": "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY",
    "useSsl": true
  },
  "paymentMethods": [
    { "name": "Cash", "sortOrder": 0, "isActive": true },
    { "name": "Corporate Card", "sortOrder": 1, "isActive": true }
  ],
  "categories": [
    { "name": "Food", "sortOrder": 0, "isActive": true },
    { "name": "Transport", "sortOrder": 1, "isActive": true }
  ],
  "commonVendors": ["Starbucks", "Uber", "Amazon"]
}
```

### Example 2: Webhook Backend (Embedded QR)
For embedded QR, keep config minimal to stay under ~2KB.

```json
{
  "version": "1.0",
  "syncBackend": "webhook",
  "webhook": {
    "url": "https://api.company.com/v1/expenses",
    "authHeader": "Bearer eyJhbGciOiJIUzI1NiIs...",
    "retryCount": 3
  },
  "webdav": {
    "url": "https://dav.company.com/files",
    "username": "expense_app",
    "password": "SecurePass123"
  },
  "paymentMethods": [
    { "name": "Cash", "sortOrder": 0, "isActive": true }
  ],
  "categories": [
    { "name": "General", "sortOrder": 0, "isActive": true }
  ],
  "commonVendors": []
}
```

---

## QR Code Generation Guidelines

### Size Recommendations

| Error Correction | Max Characters | Use Case |
|------------------|----------------|----------|
| L (7%) | ~2,900 | URL-only QR codes |
| M (15%) | ~2,400 | Small embedded configs |
| Q (25%) | ~1,700 | Medium embedded configs |
| H (30%) | ~1,400 | Large embedded configs |

**Python with error correction:**
```python
import qrcode
from qrcode.image.styledpil import StyledPilImage

qr = qrcode.QRCode(
    version=None,  # auto-size
    error_correction=qrcode.constants.ERROR_CORRECT_M,
    box_size=10,
    border=4
)
qr.add_data("https://your-config-url.com/config.json")
qr.make(fit=True)

img = qr.make_image(
    image_factory=StyledPilImage,
    embeded_image_path=None
)
img.save("qr_code.png")
```

### Best Practices

1. **Use URL format for large configs** - Enterprise configs with many vendors/categories should use URL format
2. **Use HTTPS** - App rejects non-HTTPS URLs
3. **Keep certificates valid** - Expired certificates cause scan failures
4. **Test with multiple devices** - QR readability varies by camera quality
5. **Test print and screen display** - Both should scan reliably

---

## Detecting QR Code Format

The app automatically detects the format:

1. If content starts with `https://` → Treat as URL, fetch and parse JSON
2. If content starts with `{` → Treat as embedded JSON, parse directly
3. Otherwise → Show error

---

## Version History

| Version | Changes |
|---------|---------|
| 1.0 | Initial schema with AMQP + S3 |
| 1.1 | Added syncBackend, webhook, webdav fields |
