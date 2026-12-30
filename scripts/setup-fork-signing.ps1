# Run locally on Windows, never on a hosted runner or inside a shared repo.
# Creates or reuses an owner-controlled key. Only encrypted GitHub Actions secrets
# receive credentials. The final printed fingerprint is PUBLIC and safe to share.
$ErrorActionPreference = 'Stop'
$repo = 'dioniciogarcia/BruniOTV'
$alias = 'brunio-fork'
$keytool = Get-Command keytool -ErrorAction SilentlyContinue
if (-not $keytool) { throw 'Java JDK 17+ is required (keytool must be on PATH).' }
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { throw 'Install GitHub CLI (gh), then run gh auth login.' }
& gh auth status
if ($LASTEXITCODE -ne 0) { throw 'Run gh auth login first, using your GitHub account.' }
$login = (& gh api user --jq '.login').Trim()
if ($LASTEXITCODE -ne 0 -or $login -ine 'dioniciogarcia') { throw 'Sign into GitHub as dioniciogarcia first.' }
$folder = Join-Path $env:USERPROFILE 'BruniO-Signing-Private'
$keystore = Join-Path $folder 'brunio-fork.p12'
$cert = Join-Path $folder 'brunio-fork-public.cer'
New-Item -ItemType Directory -Path $folder -Force | Out-Null
$secretNames = & gh secret list --repo $repo --json name --jq '.[].name'
if ($LASTEXITCODE -ne 0) { throw 'Unable to check existing signing configuration. Stop and check repository access.' }
if (-not (Test-Path $keystore) -and ($secretNames -contains 'BRUNIO_FORK_SIGNING_KEYSTORE_BASE64')) {
    throw 'Signing secrets already exist. Recover your existing keystore before continuing; do not generate a replacement.'
}
if (Test-Path $keystore) {
    Write-Host 'An existing key was found. It will be reused, not replaced.'
} else {
    $confirm = Read-Host 'Create the permanent signing key? Type CREATE'
    if ($confirm -cne 'CREATE') { throw 'Cancelled.' }
}
$sec = Read-Host 'Keystore password (use a strong, unique password)' -AsSecureString
$bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
try {
    $env:BRUNIO_PRIVATE_KEY_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    if ($env:BRUNIO_PRIVATE_KEY_PASSWORD -cnotmatch '^[!-~]{12,}
    if (-not (Test-Path $keystore)) {
        $repeat = Read-Host 'Confirm the password' -AsSecureString
        $second = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($repeat)
        try {
            if ([Runtime.InteropServices.Marshal]::PtrToStringBSTR($second) -cne $env:BRUNIO_PRIVATE_KEY_PASSWORD) { throw 'Passwords do not match.' }
        } finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($second) }
        & $keytool.Source -genkeypair -storetype PKCS12 -keystore $keystore -alias $alias -keyalg RSA -keysize 4096 -validity 36500 -dname 'CN=BruniO Fork, O=BruniO, C=DO' -storepass:env BRUNIO_PRIVATE_KEY_PASSWORD -keypass:env BRUNIO_PRIVATE_KEY_PASSWORD
        if ($LASTEXITCODE -ne 0) { throw 'Key generation failed.' }
    }
    & $keytool.Source -exportcert -storetype PKCS12 -keystore $keystore -alias $alias -storepass:env BRUNIO_PRIVATE_KEY_PASSWORD -file $cert
    if ($LASTEXITCODE -ne 0) { throw 'Unable to read the key; verify the password.' }
    $fingerprint = (Get-FileHash -Algorithm SHA256 -Path $cert).Hash.ToLowerInvariant()
    # Don't replace a pinned certificate (or its matching secrets) accidentally.
    $published = & gh api "repos/$repo/contents/signing/fork-certificate-sha256.txt?ref=fork-release" --jq '.content' 2>$null
    $lookupStatus = $LASTEXITCODE
    if ($lookupStatus -eq 0) {
        $pinned = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String(($published -join ''))).Trim()
        if ($pinned -ine $fingerprint) { throw 'This key does not match the pinned release certificate. STOP: recover the original key.' }
    } elseif ($lookupStatus -ne 0) {
        Write-Host 'No pinned certificate was retrieved. Only proceed for initial enrollment; never replace an existing release key.'
    }
    Write-Host "PUBLIC SHA-256 fingerprint: $fingerprint"
    Write-Host "Back up the encrypted keystore at $keystore and save its password securely, separately. Never delete or regenerate it."
    $approve = Read-Host 'After making the backup, type UPLOAD to save the key in GitHub Actions secrets'
    if ($approve -cne 'UPLOAD') { throw 'Secrets not uploaded. Keep the key and rerun when ready.' }
    function Save-Secret([string]$name,[string]$value) {
        $value | & gh secret set $name --repo $repo
        if ($LASTEXITCODE -ne 0) { throw "Failed to set $name. Reuse the same key and rerun." }
    }
    Save-Secret 'BRUNIO_FORK_SIGNING_KEYSTORE_BASE64' ([Convert]::ToBase64String([IO.File]::ReadAllBytes($keystore)))
    Save-Secret 'BRUNIO_FORK_SIGNING_STORE_PASSWORD' $env:BRUNIO_PRIVATE_KEY_PASSWORD
    Save-Secret 'BRUNIO_FORK_SIGNING_KEY_ALIAS' $alias
    Save-Secret 'BRUNIO_FORK_SIGNING_KEY_PASSWORD' $env:BRUNIO_PRIVATE_KEY_PASSWORD
    Write-Host ''
    Write-Host 'Signing secrets configured. Share ONLY the following PUBLIC fingerprint with ChatGPT:'
    Write-Host $fingerprint
} finally {
    Remove-Item Env:BRUNIO_PRIVATE_KEY_PASSWORD -ErrorAction SilentlyContinue
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    $sec.Dispose()
}
) { throw 'Use at least 12 printable ASCII characters, without spaces (for reliable CLI transfer).' }
    if (-not (Test-Path $keystore)) {
        $repeat = Read-Host 'Confirm the password' -AsSecureString
        $second = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($repeat)
        try {
            if ([Runtime.InteropServices.Marshal]::PtrToStringBSTR($second) -cne $env:BRUNIO_PRIVATE_KEY_PASSWORD) { throw 'Passwords do not match.' }
        } finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($second) }
        & $keytool.Source -genkeypair -storetype PKCS12 -keystore $keystore -alias $alias -keyalg RSA -keysize 4096 -validity 36500 -dname 'CN=BruniO Fork, O=BruniO, C=DO' -storepass:env BRUNIO_PRIVATE_KEY_PASSWORD -keypass:env BRUNIO_PRIVATE_KEY_PASSWORD
        if ($LASTEXITCODE -ne 0) { throw 'Key generation failed.' }
    }
    & $keytool.Source -exportcert -storetype PKCS12 -keystore $keystore -alias $alias -storepass:env BRUNIO_PRIVATE_KEY_PASSWORD -file $cert
    if ($LASTEXITCODE -ne 0) { throw 'Unable to read the key; verify the password.' }
    $fingerprint = (Get-FileHash -Algorithm SHA256 -Path $cert).Hash.ToLowerInvariant()
    # Don't replace a pinned certificate (or its matching secrets) accidentally.
    $published = & gh api "repos/$repo/contents/signing/fork-certificate-sha256.txt?ref=fork-release" --jq '.content' 2>$null
    $lookupStatus = $LASTEXITCODE
    if ($lookupStatus -eq 0) {
        $pinned = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String(($published -join ''))).Trim()
        if ($pinned -ine $fingerprint) { throw 'This key does not match the pinned release certificate. STOP: recover the original key.' }
    } elseif ($lookupStatus -ne 0) {
        Write-Host 'No pinned certificate was retrieved. Only proceed for initial enrollment; never replace an existing release key.'
    }
    Write-Host "PUBLIC SHA-256 fingerprint: $fingerprint"
    Write-Host "Back up the encrypted keystore at $keystore and save its password securely, separately. Never delete or regenerate it."
    $approve = Read-Host 'After making the backup, type UPLOAD to save the key in GitHub Actions secrets'
    if ($approve -cne 'UPLOAD') { throw 'Secrets not uploaded. Keep the key and rerun when ready.' }
    function Save-Secret([string]$name,[string]$value) {
        $value | & gh secret set $name --repo $repo
        if ($LASTEXITCODE -ne 0) { throw "Failed to set $name. Reuse the same key and rerun." }
    }
    Save-Secret 'BRUNIO_FORK_SIGNING_KEYSTORE_BASE64' ([Convert]::ToBase64String([IO.File]::ReadAllBytes($keystore)))
    Save-Secret 'BRUNIO_FORK_SIGNING_STORE_PASSWORD' $env:BRUNIO_PRIVATE_KEY_PASSWORD
    Save-Secret 'BRUNIO_FORK_SIGNING_KEY_ALIAS' $alias
    Save-Secret 'BRUNIO_FORK_SIGNING_KEY_PASSWORD' $env:BRUNIO_PRIVATE_KEY_PASSWORD
    Write-Host ''
    Write-Host 'Signing secrets configured. Share ONLY the following PUBLIC fingerprint with ChatGPT:'
    Write-Host $fingerprint
} finally {
    Remove-Item Env:BRUNIO_PRIVATE_KEY_PASSWORD -ErrorAction SilentlyContinue
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    $sec.Dispose()
}
