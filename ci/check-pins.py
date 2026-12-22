"""Validate live BMKG TLS paths and compare issuer keys with production pins."""
import base64
import hashlib
import re
import subprocess
from pathlib import Path

host = "www.bmkg.go.id"
source = Path("core/src/main/java/id/jejakgempa/core/data/remote/BmkgTransport.kt").read_text()
pins = set(re.findall(r'sha256/([A-Za-z0-9+/]{43}=)', source))
if len(pins) != 2:
    raise SystemExit("Expected two distinct production issuer pins")


def openssl(*args, data=b""):
    return subprocess.run(
        ["openssl", *args], input=data, stdout=subprocess.PIPE, check=True, timeout=30
    ).stdout


def issuer_pin(algorithm):
    chain = openssl(
        "s_client", "-showcerts", "-tls1_2", "-cipher", f"ECDHE-{algorithm}-AES128-GCM-SHA256",
        "-connect", f"{host}:443", "-servername", host, "-verify_hostname", host,
        "-verify_return_error", "-CAfile", "/etc/ssl/certs/ca-certificates.crt",
    )
    certificates = re.findall(b"-----BEGIN CERTIFICATE-----.*?-----END CERTIFICATE-----", chain, re.S)
    leaf, issuer = certificates[:2]
    openssl("x509", "-noout", "-checkend", "0", data=leaf)
    public_key = openssl("x509", "-pubkey", "-noout", data=issuer)
    der = openssl("pkey", "-pubin", "-outform", "DER", data=public_key)
    pin = base64.b64encode(hashlib.sha256(der).digest()).decode()
    print(algorithm, openssl("x509", "-noout", "-subject", "-issuer", "-enddate", data=issuer).decode())
    return pin


observed = {issuer_pin("ECDSA"), issuer_pin("RSA")}
if observed != pins:
    raise SystemExit("BMKG issuer rotation detected. Verify both paths before updating pins.")
print("Both independent issuer keys match BmkgTransport.")
