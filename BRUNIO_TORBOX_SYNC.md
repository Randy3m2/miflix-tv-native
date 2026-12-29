# RP295 TorBox account sync — administrator deployment

All playback and source search remain direct from device to the selected providers. The optional Supabase function only handles account sync at sign-in or explicit link/enable/unlink commands. Lite never accesses it.

## Deploy (Randy, existing Supabase project administrator)

1. Review and execute `SUPABASE_TORBOX_SYNC_RP295.sql` in the same project's SQL Editor. It creates a separate RLS-enabled table; it does not modify existing account/profile data.
2. Generate a unique 32-byte random symmetric key (for example, locally run `openssl rand -base64 32`). Add the output directly in Supabase Edge Function Secrets as `BRUNIO_TORBOX_SYNC_KEY`. Never commit, share, log or rotate it without planning migration of encrypted credentials. Protect backups of the secret; it cannot be recovered from ciphertext.
3. Deploy `supabase/functions/brunio-torbox-sync/index.ts` as `brunio-torbox-sync` using the existing project and CLI, e.g. `supabase functions deploy brunio-torbox-sync --project-ref YOUR_EXISTING_PROJECT_REF`. The function verifies the bearer against Auth itself. The standard project URL, legacy anon and service-role credentials are provided by the hosted runtime; configure them securely if absent. Do not put the service-role credential or encryption key in the Android app.
4. Verify using two independent disposable test accounts. Unauthenticated reads/writes and direct authenticated table access must fail; account A may not retrieve or change B's credential even with an injected user_id. Confirm valid opt-in, read, enable/disable, unlink tombstone, login on a second device, offline/local fallback, and account deletion cleanup. Confirm logs exclude credentials and no fetches route through this function during streaming.

## User flow

In BruniO + TorBox settings, link a valid TorBox key, then explicitly choose **Sync TorBox with my account**. An account-authorized Edge Function stores an AES-256-GCM encrypted credential using fresh random nonce and the authenticated user ID as associated data; only ciphertext and metadata reside in the database. On your next sign-in, a successful account sync restores a linked credential to Android Keystore-encrypted local storage, enabling native playback if it was enabled on the account. The server is trusted to decrypt and return the authenticated owner's key over HTTPS; this is not end-to-end encryption from the project administrator. No user secrets enter ordinary profile backups, playback requests to search indexes, or APKs. The existing settings backup separately syncs language/size preferences.

If the server function has not been deployed, existing local TorBox usage continues and the account-sync action reports unavailable. Unlinking a synchronized account requires a successful server response; other devices clear synchronized local copies on the next successful account sync. Revoke the key directly in TorBox for immediate revocation across devices.

## Native priority

Native-on means only Native and the known RenTV/Mandanguita manifest can provide VOD; the previous configured list is retained and restored when disabled. Native takes priority for eligible sources and can publish early without waiting for RenTV. RenTV can be prepared concurrently as the only fallback. Pre-resolution is forced on details/current/next episodes in the ordinary app subject to local downloads, foreground, memory, network and existing safe-warmup rules; simultaneous decoding remains optional. Live TV, sports and subtitle services are separate.
