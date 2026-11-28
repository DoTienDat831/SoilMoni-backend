# Soil Monitor backend

## JWT configuration

The backend requires `JWT_SECRET`, a Base64-encoded secret containing at least 32 random bytes. Keep this value private and provide it through the process environment. For example, create a value with:

```powershell
$env:JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

Run that in the same PowerShell process used to start Spring Boot. `JWT_EXPIRATION_MS` is optional and defaults to `3600000` (one hour).

Login returns an access token and user profile. Send the token on protected API requests as `Authorization: Bearer <accessToken>`. Logout on this stateless setup removes the token from the frontend session; the token remains valid until it expires.

