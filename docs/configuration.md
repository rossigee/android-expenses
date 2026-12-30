# Configuration Management Guide

This document describes the configuration management system for the Expense Tracker Android app, including JSON schema, validation rules, and deployment strategies.

## Overview

The configuration system allows enterprise administrators to:
- Export/import complete app settings as JSON files
- Deploy standardized configurations via QR codes
- Centrally manage payment methods, categories, and vendor lists
- Provision devices at scale with minimal user interaction

## Configuration File Format

### JSON Schema

```json
{
  "version": "1.0",
  "amqp": {
    "host": "string",
    "port": number (1-65535),
    "username": "string",
    "password": "string",
    "virtualHost": "string",
    "exchange": "string",
    "routingKey": "string",
    "useSsl": boolean
  },
  "s3": {
    "endpoint": "string",
    "region": "string",
    "bucket": "string",
    "accessKey": "string",
    "secretKey": "string",
    "useSsl": boolean
  },
  "paymentMethods": [
    {
      "name": "string",
      "sortOrder": number,
      "isActive": boolean
    }
  ],
  "categories": [
    {
      "name": "string",
      "sortOrder": number,
      "isActive": boolean
    }
  ],
  "commonVendors": ["string"]
}
```

### Complete Example

```json
{
  "version": "1.0",
  "amqp": {
    "host": "rabbitmq.company.com",
    "port": 5672,
    "username": "expense_app",
    "password": "SecureP@ssw0rd!",
    "virtualHost": "/expenses",
    "exchange": "company-expenses",
    "routingKey": "expense.created",
    "useSsl": true
  },
  "s3": {
    "endpoint": "minio.company.com:9000",
    "region": "us-east-1",
    "bucket": "expense-receipts",
    "accessKey": "AKIAIOSFODNN7EXAMPLE",
    "secretKey": "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY",
    "useSsl": true
  },
  "paymentMethods": [
    { "name": "Cash", "sortOrder": 0, "isActive": true },
    { "name": "Corporate Card", "sortOrder": 1, "isActive": true },
    { "name": "Personal Card", "sortOrder": 2, "isActive": true },
    { "name": "Bank Transfer", "sortOrder": 3, "isActive": false }
  ],
  "categories": [
    { "name": "Meals & Entertainment", "sortOrder": 0, "isActive": true },
    { "name": "Transportation", "sortOrder": 1, "isActive": true },
    { "name": "Lodging", "sortOrder": 2, "isActive": true },
    { "name": "Office Supplies", "sortOrder": 3, "isActive": true },
    { "name": "Client Gifts", "sortOrder": 4, "isActive": true },
    { "name": "Conference & Training", "sortOrder": 5, "isActive": true },
    { "name": "Other", "sortOrder": 6, "isActive": true }
  ],
  "commonVendors": [
    "Starbucks",
    "Uber",
    "Lyft",
    "Delta Airlines",
    "Marriott",
    "Amazon",
    "Office Depot",
    "FedEx"
  ]
}
```

## Field Descriptions

### Version
- **Type**: String
- **Required**: Yes
- **Values**: "1.0"
- **Description**: Configuration schema version for compatibility

### AMQP Configuration

| Field | Type | Required | Default | Description |
|-------|------|----------|---------|-------------|
| host | string | Yes | - | RabbitMQ server hostname or IP |
| port | integer | Yes | - | AMQP port (typically 5672 for plain, 5671 for SSL) |
| username | string | Yes | - | Authentication username |
| password | string | Yes | - | Authentication password |
| virtualHost | string | Yes | "/" | RabbitMQ virtual host |
| exchange | string | Yes | - | Exchange name for expense messages |
| routingKey | string | Yes | - | Routing key for message delivery |
| useSsl | boolean | Yes | - | Enable SSL/TLS encryption |

### S3 Configuration

| Field     | Type    | Required | Default     | Description                          |
|-----------|---------|----------|-------------|--------------------------------------|
| endpoint  | string  | No       | ""          | MinIO/S3 server endpoint (host:port) |
| region    | string  | No       | "us-east-1" | AWS region or MinIO region           |
| bucket    | string  | No       | ""          | Bucket name for receipt storage      |
| accessKey | string  | No       | ""          | S3/MinIO access key ID               |
| secretKey | string  | No       | ""          | S3/MinIO secret access key           |
| useSsl    | boolean | No       | true        | Enable SSL/TLS for object storage    |

### Payment Methods

Array of payment method objects:

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| name | string | Yes | Display name (e.g., "Cash", "Credit Card") |
| sortOrder | integer | Yes | Display order (0-based, lower = higher priority) |
| isActive | boolean | Yes | Whether method appears in selection lists |

**Requirements**:
- At least one payment method must be defined
- Names cannot be empty
- Duplicate names are allowed but not recommended

### Categories

Array of category objects:

| Field     | Type    | Required | Description                                      |
|-----------|---------|----------|--------------------------------------------------|
| name      | string  | Yes      | Display name (e.g., "Food & Dining")             |
| sortOrder | integer | Yes      | Display order (0-based, lower = higher priority) |
| isActive  | boolean | Yes      | Whether category appears in selection lists      |

**Requirements**:
- At least one category must be defined
- Names cannot be empty
- Duplicate names are allowed but not recommended

### Common Vendors

Array of vendor name strings:

- **Type**: Array of strings
- **Required**: No
- **Default**: Empty array
- **Description**: Pre-populated vendor list for autocomplete suggestions
- **Usage**: Users typing vendor names see suggestions from this list

## Validation Rules

The app validates imported configurations with the following rules:

### Schema Validation
- ✅ Valid JSON syntax
- ✅ All required fields present
- ✅ Correct data types for all fields
- ✅ Version equals "1.0"

### AMQP Validation
- ✅ Host is not empty
- ✅ Port is between 1 and 65535
- ✅ Username and password are present
- ✅ Exchange and routing key are not empty

### Payment Methods Validation
- ✅ At least one payment method defined
- ✅ No payment method has empty name
- ✅ All required fields present for each method

### Categories Validation
- ✅ At least one category defined
- ✅ No category has empty name
- ✅ All required fields present for each category

### Import Behavior
- ⚠️ **Replaces all existing settings**: Import is destructive
- ✅ Previous data is overwritten, not merged
- ✅ Inactive items (isActive: false) are preserved for historical reference

## Import Methods

### 1. File Import

**Steps**:
1. Open app → Settings → Config
2. Tap "Import from File"
3. Select JSON file from device storage
4. Review confirmation dialog with import summary
5. Confirm to apply configuration

**Use Cases**:
- Manual device provisioning
- Configuration testing
- Backup restoration

### 2. QR Code Import

**Steps**:
1. Open app → Settings → Config
2. Tap "Scan QR Code"
3. Grant camera permission if needed
4. Point camera at QR code
5. Review URL and confirm import
6. Configuration downloaded and applied

**Use Cases**:
- Enterprise bulk deployment
- Conference/event provisioning
- Quick onboarding

**Requirements**:
- QR code must contain HTTPS URL (HTTP not allowed)
- URL must return valid JSON configuration
- Server must support HTTPS with valid certificate

## Export Methods

### File Export

**Steps**:
1. Open app → Settings → Config
2. Tap "Export to File"
3. Choose file location
4. File saved as "expenses_config.json"

**Use Cases**:
- Configuration backup
- Template creation
- Multi-device deployment preparation

## QR Code Deployment

### Generate QR Code

1. **Host Configuration File**:
   ```bash
   # Upload to web server
   scp expenses_config.json user@server:/var/www/html/configs/
   ```

2. **Generate QR Code** (multiple options):

   Using Python:
   ```python
   import qrcode
   url = "https://company.com/configs/expenses_config.json"
   qr = qrcode.make(url)
   qr.save("expense_config_qr.png")
   ```

   Using online tool:
   - Visit https://www.qr-code-generator.com/
   - Select "URL" type
   - Enter HTTPS URL to JSON file
   - Download QR code image

   Using command line (qrencode):
   ```bash
   qrencode -o qr.png "https://company.com/configs/expenses_config.json"
   ```

3. **Distribute QR Code**:
   - Print on paper for physical distribution
   - Display on screen during onboarding
   - Include in employee handbook
   - Email as image attachment

### Enterprise Deployment Workflow

1. **Preparation**:
   - Create master configuration JSON
   - Test with single device
   - Validate all settings work correctly

2. **Hosting**:
   - Upload to company CDN or web server
   - Ensure HTTPS enabled with valid certificate
   - Set appropriate cache headers (short TTL for updates)
   - Configure CORS if needed

3. **Distribution**:
   - Generate QR code from configuration URL
   - Print or display QR code at deployment location
   - Document URL for manual entry fallback

4. **Provisioning**:
   - Users install app from Play Store
   - On first launch or in Settings, scan QR code
   - Configuration auto-applied
   - Users immediately ready to track expenses

5. **Updates**:
   - Modify master JSON on server
   - Users re-scan same QR code to update
   - Or push new QR code for major changes

## Security Best Practices

### Credential Management
- ⚠️ **Never commit credentials to version control**
- ✅ Use environment-specific configuration files
- ✅ Rotate credentials regularly
- ✅ Use strong, unique passwords
- ✅ Consider secret management service for credential storage

### File Security
- ⚠️ Configuration files contain sensitive credentials
- ✅ Use HTTPS for QR code URLs (enforced by app)
- ✅ Restrict web server access with authentication if possible
- ✅ Use temporary URLs with expiration if deploying at scale
- ✅ Delete local configuration files after import

### Network Security
- ✅ Always enable SSL/TLS (useSsl: true) in production
- ✅ Use valid SSL certificates, not self-signed
- ✅ Verify RabbitMQ and MinIO server certificates
- ✅ Use VPN or private network for sensitive deployments

## Troubleshooting

### Import Fails with "Invalid JSON format"
- Validate JSON syntax using online validator (jsonlint.com)
- Check for trailing commas, missing quotes, or brackets
- Ensure file encoding is UTF-8

### Import Fails with "Unsupported configuration version"
- Current app only supports version "1.0"
- Check version field in JSON file
- Update app to latest version

### Import Fails with "AMQP host cannot be empty"
- Verify all required AMQP fields are present
- Check for typos in field names
- Ensure values are not empty strings

### Import Fails with "Invalid AMQP port"
- Port must be integer between 1-65535
- Check for quotation marks (should be number, not string)
- Typical ports: 5672 (plain), 5671 (SSL)

### Import Fails with "At least one payment method is required"
- paymentMethods array cannot be empty
- Add at least one payment method object
- Verify array syntax is correct

### Import Fails with "At least one category is required"
- categories array cannot be empty
- Add at least one category object
- Verify array syntax is correct

### QR Code Scan Shows "Only HTTPS URLs are allowed"
- App enforces HTTPS for security
- Update server to support HTTPS
- Obtain SSL certificate (Let's Encrypt is free)
- Cannot be disabled in app

### QR Code Scan Shows "Network error"
- Check device has internet connectivity
- Verify URL is accessible from device network
- Check firewall/proxy settings
- Verify URL returns JSON (not HTML error page)

### Configuration Downloaded But Import Fails
- Check server returns correct Content-Type (application/json)
- Verify JSON structure matches schema
- Check app logs for specific validation error
- Test JSON file with manual file import first

## Examples

### Minimal Configuration
```json
{
  "version": "1.0",
  "amqp": {
    "host": "localhost",
    "port": 5672,
    "username": "guest",
    "password": "guest",
    "virtualHost": "/",
    "exchange": "expenses",
    "routingKey": "expense.created",
    "useSsl": false
  },
  "s3": {
    "endpoint": "",
    "region": "us-east-1",
    "bucket": "",
    "accessKey": "",
    "secretKey": "",
    "useSsl": true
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

### Production Configuration
```json
{
  "version": "1.0",
  "amqp": {
    "host": "amqp.production.company.com",
    "port": 5671,
    "username": "expense_prod",
    "password": "Str0ng!P@ssw0rd",
    "virtualHost": "/production",
    "exchange": "expenses-prod",
    "routingKey": "expense.created",
    "useSsl": true
  },
  "s3": {
    "endpoint": "s3.production.company.com:9000",
    "region": "us-east-1",
    "bucket": "prod-expense-receipts",
    "accessKey": "PROD_ACCESS_KEY",
    "secretKey": "PROD_SECRET_KEY",
    "useSsl": true
  },
  "paymentMethods": [
    { "name": "Corporate Amex", "sortOrder": 0, "isActive": true },
    { "name": "Corporate Visa", "sortOrder": 1, "isActive": true },
    { "name": "Cash Advance", "sortOrder": 2, "isActive": true },
    { "name": "Personal (Reimbursable)", "sortOrder": 3, "isActive": true }
  ],
  "categories": [
    { "name": "Airfare", "sortOrder": 0, "isActive": true },
    { "name": "Ground Transportation", "sortOrder": 1, "isActive": true },
    { "name": "Lodging", "sortOrder": 2, "isActive": true },
    { "name": "Meals", "sortOrder": 3, "isActive": true },
    { "name": "Client Entertainment", "sortOrder": 4, "isActive": true },
    { "name": "Office Supplies", "sortOrder": 5, "isActive": true },
    { "name": "Software/Subscriptions", "sortOrder": 6, "isActive": true },
    { "name": "Conference/Training", "sortOrder": 7, "isActive": true },
    { "name": "Other", "sortOrder": 8, "isActive": true }
  ],
  "commonVendors": [
    "Delta Airlines",
    "United Airlines",
    "American Airlines",
    "Uber",
    "Lyft",
    "Marriott",
    "Hilton",
    "Hyatt",
    "Starbucks",
    "Amazon",
    "Apple",
    "Microsoft",
    "Office Depot",
    "Staples",
    "FedEx",
    "UPS"
  ]
}
```

## Version History

### Version 1.0 (Current)
- Initial configuration schema
- AMQP and S3 settings
- Payment methods and categories
- Common vendors list
- QR code provisioning support
