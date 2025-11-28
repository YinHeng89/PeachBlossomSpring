# PeachBlossomSpring (隐私通讯录) AI Coding Instructions

## Project Overview
Privacy-focused contacts manager Android app that displays caller information via floating window during calls. Users manage a private contact database separate from system contacts, with VCF import support.

## Architecture & Key Components

### Core Service Architecture
- **CallService**: Monitors phone state via `TelephonyManager.PhoneStateListener`, triggers floating window on incoming calls
- **FloatingWindowService**: Displays overlay window with contact name/number during calls using `WindowManager.TYPE_APPLICATION_OVERLAY`
- **DBHelper**: SQLite database wrapper for contact storage (schema: `_id`, `name`, `phone`, `head`)

### Service Communication Pattern
Services communicate via Intent actions:
```java
// Show floating window with contact info
Intent updateIntent = new Intent(context, FloatingWindowService.class);
updateIntent.setAction(FloatingWindowService.ACTION_UPDATE_TEXT);
updateIntent.putExtra(FloatingWindowService.EXTRA_PHONE_NUMBER, phoneNumber);
startService(updateIntent);

// Hide floating window
Intent hideIntent = new Intent(context, FloatingWindowService.class);
hideIntent.setAction(FloatingWindowService.ACTION_HIDE_WINDOW);
startService(hideIntent);
```

### Activity Structure
- **MainActivity**: Navigation drawer host with three fragments (Home/Collect/About), starts both services on create
- **AddContactActivity**: Simple form for manual contact addition with duplicate check
- **HomeFragment**: ListView displaying contacts from SQLite, click-to-dial functionality

## Critical Patterns & Conventions

### Contact Data Flow
1. Import: VCF file → `VCFParser.parseContacts()` → duplicate check → `DBHelper.addContact()`
2. Display: `DBHelper` query → `ContactsList` adapter → ListView in `HomeFragment`
3. Lookup: Incoming call → phone number → `DBHelper.getContactNameByPhone()` → floating window

### VCF Import Specifics
- Parser handles `QUOTED-PRINTABLE` encoded names using Apache Commons Codec
- Filters duplicate phone numbers within single import using `HashSet`
- Supports multiple TEL types: `TEL;CELL:`, `TEL;CELL;PREF:`, `TEL;HOME:`, `TEL;WORK:`
- Shows import summary with duplicate count: "成功导入X个联系人，忽略Y人"

### Permission Model
Required runtime permissions (API 33+):
- `READ_PHONE_STATE` - monitor call state
- `SYSTEM_ALERT_WINDOW` - overlay floating window
- `READ_CALL_LOG` - access call information

## Build & Development

### Gradle Configuration
- **Build System**: Gradle 8.2.2 with Kotlin DSL
- **Target SDK**: 34, **Min SDK**: 33 (Android 13+)
- **Java Version**: 1.8 (sourceCompatibility/targetCompatibility)
- **View Binding**: Enabled (`buildFeatures.viewBinding = true`)

### Key Dependencies
- Material Design: `com.google.android.material:material:1.11.0`
- Navigation Component: `androidx.navigation:navigation-fragment:2.7.7`
- Apache Commons Codec: `commons-codec:commons-codec:1.15` (for VCF parsing)

### Build Commands
```powershell
# Build debug APK
.\gradlew assembleDebug

# Build release APK  
.\gradlew assembleRelease

# Install to device
.\gradlew installDebug
```

## Code Style & Language
- **Primary Language**: Java (not Kotlin)
- **Comments**: Chinese comments for business logic explanations
- Use `@SuppressLint` for unavoidable warnings (e.g., `@SuppressLint("Range")` for cursor column indices)

## Testing & Debugging
Test scenarios requiring physical device or emulator with phone capabilities:
1. Import VCF with duplicate contacts
2. Incoming call triggers floating window display
3. Floating window shows contact name or phone number
4. Window dismisses after call ends (IDLE state)

## Common Pitfalls
- `FloatingWindowService` requires `TYPE_APPLICATION_OVERLAY` permission granted by user
- Services started in `MainActivity.onCreate()` persist across activity lifecycle
- Database queries in `HomeFragment` recreate on every view creation (no caching)
- VCF parser expects specific encoding: `FN;CHARSET=UTF-8;ENCODING=QUOTED-PRINTABLE:`
