param(
    [Parameter(Position = 0)]
    [ValidateSet('server', 'client')]
    [string]$Mode = 'server',
    [ValidateRange(1, 65535)]
    [int]$Port = 8080,
    [ValidateRange(1, 2147483647)]
    [int]$Threads = [Environment]::ProcessorCount,
    [string]$Issuer = 'CN=J1 Issuer',
    [string]$BindAddress = '0.0.0.0',
    [string]$ServerHost = 'localhost',
    [string]$Name = 'Alice',
    [string]$Out = 'client',
    [ValidateRange(0, 2147483647)]
    [int]$Delay = 0,
    [switch]$Disconnect
)

$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
        throw 'Install JDK 21 or newer and add java to PATH.'
    }
    if (-not (Get-Command mvn.cmd -ErrorAction SilentlyContinue)) {
        throw 'Install Maven and add mvn.cmd to PATH.'
    }

    if ($Mode -eq 'server') {
        $address = $null
        if (-not [System.Net.IPAddress]::TryParse($BindAddress, [ref]$address)) {
            $address = [System.Net.Dns]::GetHostAddresses($BindAddress)[0]
        }
        $probe = [System.Net.Sockets.TcpListener]::new($address, $Port)
        try {
            $probe.Start()
        } catch {
            Write-Host "Cannot listen on ${BindAddress}:$Port. $($_.Exception.Message)" -ForegroundColor Red
            Write-Host 'If the port is in use, stop the previous server or choose another port:'
            Write-Host ".\run.ps1 server -Port 9090 -Threads $Threads"
            exit 1
        } finally {
            $probe.Stop()
        }
    }

    Write-Host 'Building project...'
    & mvn.cmd -q package
    if ($LASTEXITCODE -ne 0) { throw 'Maven build failed.' }

    $jar = 'target/key-server-1.0.0.jar'
    if ($Mode -eq 'server') {
        $signingKey = '.artifacts/issuer.key'
        if (-not (Test-Path -LiteralPath $signingKey)) {
            New-Item -ItemType Directory -Path '.artifacts' -Force | Out-Null
            Write-Host 'Creating signing key...'
            & java -cp $jar org.example.keyserver.SigningKeyTool '.artifacts/issuer'
            if ($LASTEXITCODE -ne 0) { throw 'Signing key generation failed.' }
        }
        Write-Host "Starting server on ${BindAddress}:$Port ($Threads generation threads). Ctrl+C to stop."
        & java -cp $jar org.example.keyserver.KeyServer --host $BindAddress --port $Port `
            --threads $Threads --signing-key $signingKey --issuer $Issuer
    } else {
        $clientArgs = @('--name', $Name, '--host', $ServerHost, '--port', "$Port",
            '--out', $Out, '--delay', "$Delay")
        if ($Disconnect) { $clientArgs += '--disconnect' }
        Write-Host "Connecting to ${ServerHost}:$Port..."
        & java -cp $jar org.example.keyserver.KeyClient @clientArgs
    }
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
} finally {
    Pop-Location
}
