# Leer el contenido del .conf y generar QR con una API web
$conf = Get-Content .\2022101182.conf -Raw
$encoded = [System.Uri]::EscapeDataString($conf)
Start-Process "https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=$encoded"