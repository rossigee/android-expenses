# CI/CD Pipeline Documentation

This document describes the Continuous Integration and Continuous Deployment (CI/CD) pipeline for the Expense Tracker Android application.

## Overview

The project uses **Gitea Actions** for automated builds, tests, and releases. Two main workflows are configured:

1. **Android CI** (`android-ci.yml`) - Continuous Integration for commits and pull requests
2. **Android Release** (`android-release.yml`) - Automated release builds for tagged versions

## Workflows

### 1. Android CI Workflow

**Trigger Events**:
- Push to `master` branch
- Pull requests targeting `master`

**Jobs**:

#### Build Job
- Checks out code
- Sets up JDK 21 with Gradle caching
- Grants execute permission for gradlew
- Sets up Android SDK (downloads command-line tools, accepts licenses, installs platforms and build-tools)
- Runs the unit test suite with `./gradlew :expenses:testDebugUnitTest`
- Runs lint with `./gradlew :expenses:lintDebug`
- Builds the project with `./gradlew assembleDebug`

**Artifacts**:
None currently (can be added if needed)

### 2. Android Release Workflow

**Trigger Events**:
- Push of tags matching pattern `v*` (e.g., v0.1.0, v1.0.0)

**Jobs**:

#### Release Job
- Checks out code
- Sets up JDK 21 with Gradle caching
- Grants execute permission for gradlew
- Sets up Android SDK (downloads command-line tools, accepts licenses, installs platforms and build-tools)
- Extracts version from git tag
- Builds release APK
- Signs APK with keystore credentials
- Creates Gitea Release with:
  - Signed APK attachment
  - Auto-generated release notes
  - Links to configuration documentation
- Uploads signed APK as artifact (90-day retention)

**Artifacts**:
- `app-release-{version}`: Signed production APK

## Prerequisites

### For CI Workflow
No secrets required - runs on public runners with default configuration.

### For Release Workflow

Required Gitea repository secrets:

| Secret Name | Description | How to Generate |
|-------------|-------------|-----------------|
| `SIGNING_KEY` | Base64-encoded Android keystore | See [Keystore Setup](#keystore-setup) below |
| `KEY_ALIAS` | Keystore alias name | From keystore creation |
| `KEY_STORE_PASSWORD` | Keystore password | From keystore creation |
| `KEY_PASSWORD` | Key password | From keystore creation |

## Keystore Setup

### Generate Keystore

```bash
# Generate new keystore (one-time setup)
keytool -genkey -v \
  -keystore expense-tracker.keystore \
  -alias expense-tracker-key \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000

# You will be prompted for:
# - Keystore password (remember this for KEY_STORE_PASSWORD)
# - Key password (remember this for KEY_PASSWORD)
# - Distinguished Name info (organization, location, etc.)
```

### Convert Keystore to Base64

```bash
# macOS/Linux
base64 -i expense-tracker.keystore -o keystore.base64.txt

# Or use openssl
openssl base64 -in expense-tracker.keystore -out keystore.base64.txt
```

### Add Secrets to Gitea

1. Navigate to repository → Settings → Secrets → Actions
2. Click "New repository secret"
3. Add each secret:
   - Name: `SIGNING_KEY`
   - Value: Contents of `keystore.base64.txt`

   - Name: `KEY_ALIAS`
   - Value: `expense-tracker-key` (or your alias)

   - Name: `KEY_STORE_PASSWORD`
   - Value: Your keystore password

   - Name: `KEY_PASSWORD`
   - Value: Your key password

**Security Note**: Never commit keystore files or passwords to version control.

## Usage

### Running CI Builds

**Automatic**:
CI runs automatically on:
- Every push to `master` or `develop`
- Every pull request to `master` or `develop`

**Manual**:
1. Go to Actions tab in Gitea
2. Select "Android CI" workflow
3. Click "Run workflow"
4. Select branch and click "Run workflow"

### Creating Releases

1. **Tag the commit**:
   ```bash
   git tag -a v0.2.0 -m "Release version 0.2.0"
   git push origin v0.2.0
   ```

2. **Workflow automatically**:
   - Builds release APK
   - Signs with keystore
   - Creates Gitea Release
   - Uploads signed APK

3. **Download release**:
   - Go to Releases page
   - Find your version
   - Download signed APK

### Version Numbering

Follow semantic versioning: `vMAJOR.MINOR.PATCH`

- **MAJOR**: Breaking changes, incompatible API changes
- **MINOR**: New features, backwards-compatible
- **PATCH**: Bug fixes, backwards-compatible

Examples:
- `v0.1.0` - Initial release
- `v0.2.0` - Added QR code configuration
- `v0.2.1` - Fixed sync bug
- `v1.0.0` - Production-ready, stable API

## Gradle Configuration

The project is configured with standard Android build setup in `build.gradle.kts`:

```kotlin
android {
    compileSdk = 36

    defaultConfig {
        applicationId = "org.golder.expenses"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}
```

**Note**: Update `versionCode` and `versionName` in `build.gradle.kts` before creating releases.

## Artifact Retention

| Artifact | Retention Period | Purpose |
|----------|------------------|---------|
| Debug APK | 14 days | CI verification, testing |
| Lint Results | 7 days | Code quality review |
| Release APK | 90 days | Production distribution |

## Troubleshooting

### Build Fails: "Permission denied" for gradlew
**Solution**: Workflow includes `chmod +x gradlew` step. If still failing, ensure gradlew has execute permissions in repository:
```bash
git update-index --chmod=+x gradlew
git commit -m "Fix gradlew permissions"
git push
```

### Release Fails: "Keystore not found"
**Solution**: Verify `SIGNING_KEY` secret is set and contains valid base64-encoded keystore.

### Release Fails: "Incorrect keystore password"
**Solution**: Verify `KEY_STORE_PASSWORD` and `KEY_PASSWORD` secrets match keystore creation values.

### Test Reporter Fails
**Solution**: Ensure tests generate JUnit XML reports in expected location (`**/build/test-results/test/*.xml`).

### Workflow Not Triggering
**Solutions**:
- Verify workflow files are in `.gitea/workflows/` directory
- Check branch names match trigger conditions
- For releases, ensure tag matches `v*` pattern
- Check Actions tab for any disabled workflows

## Future Enhancements

Planned CI/CD improvements:

- [ ] Integration tests with Android emulator
- [ ] Code coverage reports with Codecov
- [ ] Automated screenshot generation
- [ ] Play Store deployment automation
- [ ] Slack/Email notifications on build status
- [ ] Security scanning with tools like OWASP Dependency-Check
- [ ] Performance testing and benchmarking
- [ ] Multi-variant builds (staging, production)
- [ ] Automated changelog generation

## Best Practices

### Branching Strategy
- `master` - Production-ready code, protected branch
- `develop` - Integration branch for features
- `feature/*` - Feature development branches
- `hotfix/*` - Critical bug fixes

### Commit Messages
Follow conventional commits format:
```
feat: Add QR code scanner for configuration
fix: Resolve photo upload issue on Android 12
docs: Update configuration guide
chore: Update dependencies
```

### Pull Request Process
1. Create feature branch from `develop`
2. Implement changes and commit
3. Push branch and create PR to `develop`
4. CI runs automatically on PR
5. Review lint and test results
6. Merge after approval and successful CI

### Release Process
1. Merge `develop` into `master`
2. Update version in `build.gradle.kts`
3. Commit version bump
4. Create and push tag
5. Release workflow runs automatically
6. Verify release on Gitea Releases page
7. Test signed APK before distribution

## Monitoring

### Build Status
- View in Actions tab on Gitea
- Build badges can be added to README:
  ```markdown
  ![Android CI](https://gitea.com/username/repo/actions/workflows/android-ci.yml/badge.svg)
  ```

### Notifications
Configure in repository Settings → Notifications:
- Email on workflow failure
- Gitea notifications for workflow runs

## Resources

- [Gitea Actions Documentation](https://docs.gitea.com/usage/actions)
- [Android Build Action](https://github.com/actions/setup-java)
- [Sign Android Release Action](https://github.com/r0adkll/sign-android-release)
- [Android Developer Guide](https://developer.android.com/studio/publish/app-signing)
