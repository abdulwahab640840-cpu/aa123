# DARK PAY Android

Native Android app for package `com.darkpay.wallet`.

- Connects to the existing Supabase project with its publishable client key and RLS.
- Phone/password sign-in and registration UI.
- Reads the authenticated user's wallet balance from `public.darkpay_profiles`.
- No demo users, balances, transactions, admin credentials, or seeded settings.
- GitHub Actions builds a debug APK on pushes to `main`.

## Build
GitHub → Actions → DARK PAY Android APK. Download the `DARK-PAY-APK` artifact after a successful run.

## Release readiness
This first build milestone covers authentication UI and connected balance read. Transaction PIN enrollment/verification, deposit/withdrawal/transfer Edge Functions, private proof/receipt storage, and push notifications still need implementation and tests before real money movement. Never add a Supabase service-role key or Firebase service-account private key to this repository or APK.
