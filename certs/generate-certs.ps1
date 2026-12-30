param(
    [string]$OutDir = $PSScriptRoot,
    [string]$StorePassword = "changeit",
    [int]$Days = 825
)

$ErrorActionPreference = "Stop"

function Resolve-Tool {
    param([string]$Name, [string[]]$Fallbacks)
    $cmd = Get-Command $Name -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    foreach ($path in $Fallbacks) {
        if (Test-Path $path) { return $path }
    }
    throw "Required tool '$Name' not found on PATH or in standard locations."
}

$openssl = Resolve-Tool "openssl" @(
    "C:\Program Files\Git\usr\bin\openssl.exe",
    "C:\Program Files\OpenSSL-Win64\bin\openssl.exe"
)
$keytool = Resolve-Tool "keytool" @(
    "$env:JAVA_HOME\bin\keytool.exe",
    "C:\Program Files\Java\jdk-25.0.5.1\bin\keytool.exe"
)

New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

$caKey = Join-Path $OutDir "ca.key"
$caCrt = Join-Path $OutDir "ca.crt"
$caSrl = Join-Path $OutDir "ca.srl"

Write-Host "Generating local CA..."
& $openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:4096 -out $caKey
& $openssl req -x509 -new -nodes -key $caKey -sha256 -days 3650 `
    -subj "/CN=LittleThreads-Dev-CA/O=Little Threads/C=IN" -out $caCrt

$services = @(
    @{ Name = "billing-service"; San = "DNS:localhost,DNS:billing-service,IP:127.0.0.1"; Ext = "serverAuth,clientAuth"; Pkcs8Der = $true; Keystore = $true },
    @{ Name = "postgres";        San = "DNS:localhost,DNS:postgres,IP:127.0.0.1";        Ext = "serverAuth";            Pkcs8Der = $false; Keystore = $false },
    @{ Name = "redis";           San = "DNS:localhost,DNS:redis,IP:127.0.0.1";           Ext = "serverAuth";            Pkcs8Der = $false; Keystore = $false },
    @{ Name = "order-service";   San = "DNS:localhost,DNS:order-service,IP:127.0.0.1";   Ext = "serverAuth,clientAuth"; Pkcs8Der = $false; Keystore = $true },
    @{ Name = "api-gateway";     San = "DNS:localhost,DNS:api-gateway,IP:127.0.0.1";     Ext = "serverAuth,clientAuth"; Pkcs8Der = $false; Keystore = $true },
    @{ Name = "smoke-client";    San = "DNS:localhost,DNS:smoke-client,IP:127.0.0.1";    Ext = "clientAuth";            Pkcs8Der = $false; Keystore = $true }
)

foreach ($svc in $services) {
    $name = $svc.Name
    $key = Join-Path $OutDir "$name.key"
    $csr = Join-Path $OutDir "$name.csr"
    $crt = Join-Path $OutDir "$name.crt"
    $cnf = Join-Path $OutDir "$name.ext.cnf"

    @"
basicConstraints = CA:FALSE
keyUsage = digitalSignature, keyEncipherment
extendedKeyUsage = $($svc.Ext)
subjectAltName = $($svc.San)
"@ | Set-Content -Path $cnf -Encoding ascii

    Write-Host "Generating cert for $name..."
    & $openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out $key
    & $openssl req -new -key $key -subj "/CN=$name/O=Little Threads/C=IN" -out $csr
    & $openssl x509 -req -in $csr -CA $caCrt -CAkey $caKey -CAcreateserial `
        -out $crt -days $Days -sha256 -extfile $cnf

    if ($svc.Pkcs8Der) {
        $pk8 = Join-Path $OutDir "$name.pk8"
        & $openssl pkcs8 -topk8 -inform PEM -outform DER -in $key -out $pk8 -nocrypt
    }

    if ($svc.Keystore) {
        $p12 = Join-Path $OutDir "$name.p12"
        & $openssl pkcs12 -export -in $crt -inkey $key -certfile $caCrt `
            -name $name -out $p12 -passout "pass:$StorePassword"
    }

    Remove-Item $csr, $cnf -ErrorAction SilentlyContinue
}

$trustP12 = Join-Path $OutDir "truststore.p12"
$trustJks = Join-Path $OutDir "truststore.jks"
Remove-Item $trustP12, $trustJks, $caSrl -ErrorAction SilentlyContinue

& $keytool -importcert -noprompt -alias littlethreads-ca -file $caCrt `
    -keystore $trustP12 -storetype PKCS12 -storepass $StorePassword
& $keytool -importcert -noprompt -alias littlethreads-ca -file $caCrt `
    -keystore $trustJks -storetype JKS -storepass $StorePassword

Write-Host "mTLS certificates generated in $OutDir"
