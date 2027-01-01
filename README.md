# GPayTracker

Native Android app built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Room (SQLite)** that tracks outgoing payments exclusively from **Google Pay India** (`com.google.android.apps.nbu.paisa.user`).

## Features

- **Google Pay India Notification Listener (`GPayNotificationListenerService`)**
  - Strictly filters notifications by package name `com.google.android.apps.nbu.paisa.user`.
  - Extracts outgoing debit payments using regex patterns supporting `₹`, `Rs.`, `Rs`, and `INR` (with commas and decimals), such as `"Paid ₹249 to Swiggy"`, `"Sent ₹500 to Rahul"`, `"You paid Zomato ₹320"`, `"Payment of Rs. 1,499 to Amazon Pay successful"`, and `"₹890 paid to BigBasket"`.
  - Ignores promotional, cashback, reward, scratch card, received/credit, refund, failed, declined, collect request, reminder, and AutoPay notifications.
  - Deduplicates using a SHA-256 hash of `(normalized amount, normalized merchant, timestamp rounded to 1 minute)`, enforced both in Room (`dedupHash` unique index) and in a TTL-backed pending notification cache.

- **Interactive 4-Button Categorization Notification (Custom `RemoteViews`)**
  - Uses `setCustomContentView` (collapsed) and `setCustomBigContentView` (expanded) with `DecoratedCustomViewStyle` to display 4 directly clickable buttons: **Food**, **Travel**, **Daily**, and **Others** (overcoming `NotificationCompat.addAction()`'s 3-button limit).
  - Tapping any button fires `CategoryActionReceiver`, which dismisses the notification immediately and inserts the payment into Room (`Food`, `Travel`, `Daily Expense`, or `Others`).
  - Tapping the notification body opens the in-app **Quick-Pick Category** bottom sheet where you can add notes and pick a category.

- **Room Database (`ExpenseEntity`)**
  - Fields: `id`, `amount`, `merchant`, `category`, `rawText`, `timestamp`, `notes`, plus an indexed unique `dedupHash`.

- **Jetpack Compose + Material 3 UI**
  - **Onboarding / Permissions Banner**: Guides users to grant Notification Access (`ACTION_NOTIFICATION_LISTENER_SETTINGS`) and Post Notifications (`POST_NOTIFICATIONS` on Android 13+), and includes a **Simulate GPay Payment** debug button to test the real parser + custom RemoteViews flow without spending real money.
  - **Home / Expenses List**: Monthly spend card with month navigation and stacked category breakdown bar, Indian numbering (`en-IN`) rupee formatting, scrollable category filter chips with counts, and date-grouped transactions.
  - **Edit Bottom Sheet**: Tap any transaction to edit amount, merchant, category, or notes, view the original raw GPay notification text, or delete it with confirmation.

## Project Structure

- `app/src/main/java/com/gpaytracker/domain/` — `GPayPaymentParser`, `PaymentDeduplicator`, `CurrencyFormatter`
- `app/src/main/java/com/gpaytracker/data/` — `ExpenseEntity`, `ExpenseDao`, `GPayTrackerDatabase`, `ExpenseRepository`, `ExpenseCategory`, `PendingPayment`
- `app/src/main/java/com/gpaytracker/notification/` — `GPayNotificationListenerService`, `CategorizationNotifier`, `CategoryActionReceiver`, `PendingPaymentCache`, `PaymentSimulator`
- `app/src/main/java/com/gpaytracker/ui/` — Material 3 theme, `ExpenseViewModel`, `HomeScreen`, and Compose bottom sheets/cards
- `app/src/main/res/layout/` — `notification_categorize_collapsed.xml` and `notification_categorize_expanded.xml`
- `app/src/test/java/com/gpaytracker/` — Unit tests for regex parsing, deduplication, and INR formatting

## Building & Testing

Open the project in Android Studio, or run from the command line:

```bash
./gradlew testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.
