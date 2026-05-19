# PesaFlow - M-PESA SMS Transaction Tracker

PesaFlow automatically parses M-PESA transaction SMS messages from your phone and organizes them into a clean, searchable dashboard. Track your money in, money out, transaction costs, and account balance — all from your SMS inbox.

## Features

- **Automatic SMS Parsing** — Reads M-PESA messages from your inbox and extracts transaction details
- **Transaction Classification** — Categorizes every transaction: Money Sent, Received, Paybill, Till, Airtime, Withdrawal, Fuliza, Investment
- **Transaction Costs** — Captures and displays transaction fees separately
- **Balance Tracking** — Shows your latest M-PESA balance (masked for privacy)
- **PIN Lock** — App locks with a 4-digit PIN when you leave, keeps your financial data private
- **Session Timeout** — Auto-locks after 5 minutes of inactivity
- **Search & Filter** — Search transactions by name, phone number, or transaction code
- **Dark Mode** — Full light/dark theme support

## How It Works

1. Grant SMS read permission on first launch
2. PesaFlow scans your SMS inbox for messages from "MPESA"
3. Each message is parsed to extract: amount, type, name, phone/account, date, balance, and fees
4. Transactions are stored locally on your device — no data ever leaves your phone

## Message Types Detected

| Type | Example |
|------|---------|
| Money Sent | "Confirmed. Ksh100.00 sent to JOHN DOE 0712345678 on 1/1/24 at 10:00 AM" |
| Money Received | "Confirmed. You have received Ksh500.00 from JANE DOE 0723456789 on 1/1/24 at 2:00 PM" |
| Paybill | "Confirmed. Ksh200.00 sent to KPLC PREPAID for account 1234567" |
| Till | "Confirmed. Ksh50.00 paid to SUPERMARKET on 1/1/24 at 3:00 PM" |
| Airtime | "Confirmed. You bought Ksh30.00 airtime on 1/1/24 at 4:00 PM" |
| Withdrawal | "Give Ksh1000.00 cash to Agent Name OTC Nairobi" |
| Fuliza | Fuliza M-PESA repayments and notifications |
| Investment | Unit Trust, MMF, and other investment transactions |
| Mini-Statements | Multi-transaction SMS split into individual entries |

## Privacy & Security

- **All data stays on your device** — no cloud sync, no data sharing
- **PIN protection** — set a 4-digit PIN to lock the app
- **Auto-lock** — app locks when you switch away or after 5 minutes idle
- **Balance masking** — M-PESA balance is hidden by default, tap to reveal

## Tech Stack

- **Kotlin** — 100% native Android
- **Jetpack Compose** — Modern declarative UI
- **Room Database** — Local SQLite storage
- **Hilt/Dagger** — Dependency injection
- **Material 3** — Design system

## Requirements

- Android 8.0 (API 26) or higher
- M-PESA SMS messages from Safaricom (Kenya)

## Build & Run

```bash
# Clone the repository
git clone https://github.com/brian6870/pesaflow.git
cd pesaflow

# Set JAVA_HOME
export JAVA_HOME=/path/to/jdk-17

# Build debug APK
./gradlew assembleDebug

# Install on connected device
adb install app/build/outputs/apk/debug/app-debug.apk
LicenseThis project is proprietary. All rights reserved.
